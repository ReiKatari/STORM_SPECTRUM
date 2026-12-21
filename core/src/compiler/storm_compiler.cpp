#include "storm_compiler.hpp"
#include <algorithm>
#include <cstring>

namespace storm::compiler {

#if defined(_MSC_VER) && (defined(_M_X64) || defined(_M_IX86))
#include <intrin.h>
#endif
#if defined(__ARM_NEON) || defined(__aarch64__) || defined(_M_ARM64)
#include <arm_neon.h>
#define STORM_SPEC_HAS_NEON 1
#endif

static bool cpu_supports_avx2() {
#if defined(__x86_64__) || defined(_M_X64)
  #if defined(_MSC_VER)
    int info[4] = {};
    __cpuid(info, 0);
    if (info[0] < 7) return false;
    __cpuidex(info, 7, 0);
    return (info[1] & (1 << 5)) != 0;
  #elif defined(__GNUC__) || defined(__clang__)
    return __builtin_cpu_supports("avx2");
  #else
    return false;
  #endif
#else
    return false;
#endif
}

static bool simd_diff_64_bytes(const uint8_t* a, const uint8_t* b) {
#if defined(STORM_SPEC_HAS_NEON)
    uint8x16_t d0 = veorq_u8(vld1q_u8(a + 0),  vld1q_u8(b + 0));
    uint8x16_t d1 = veorq_u8(vld1q_u8(a + 16), vld1q_u8(b + 16));
    uint8x16_t d2 = veorq_u8(vld1q_u8(a + 32), vld1q_u8(b + 32));
    uint8x16_t d3 = veorq_u8(vld1q_u8(a + 48), vld1q_u8(b + 48));
    uint8x16_t acc = vorrq_u8(vorrq_u8(d0, d1), vorrq_u8(d2, d3));
  #if defined(__aarch64__) || defined(_M_ARM64)
    return vmaxvq_u32(vreinterpretq_u32_u8(acc)) != 0u;
  #else
    uint64x2_t q = vreinterpretq_u64_u8(acc);
    return (vgetq_lane_u64(q, 0) | vgetq_lane_u64(q, 1)) != 0u;
  #endif
#else
    (void)cpu_supports_avx2();
    return std::memcmp(a, b, 64) != 0;
#endif
}

static void simd_swizzle_rgba_bgra_16(const uint8_t* src, uint8_t* dst) {
#if defined(STORM_SPEC_HAS_NEON)
#if defined(__aarch64__) || defined(_M_ARM64)
    static const uint8_t kIdx[16] = {2,1,0,3, 6,5,4,7, 10,9,8,11, 14,13,12,15};
    uint8x16_t tbl = vld1q_u8(kIdx);
    vst1q_u8(dst, vqtbl1q_u8(vld1q_u8(src), tbl));
#else
    for (int i = 0; i < 16; i += 4) { dst[i]=src[i+2]; dst[i+1]=src[i+1]; dst[i+2]=src[i]; dst[i+3]=0xFFu; }
#endif
#else
    for (int i = 0; i < 16; i += 4) {
        dst[i + 0] = src[i + 2];
        dst[i + 1] = src[i + 1];
        dst[i + 2] = src[i + 0];
        dst[i + 3] = 0xFFu;
    }
#endif
}


namespace {

constexpr uint8_t FLAG_C  = 0x01;
constexpr uint8_t FLAG_N  = 0x02;
constexpr uint8_t FLAG_PV = 0x04;
constexpr uint8_t FLAG_3  = 0x08;
constexpr uint8_t FLAG_H  = 0x10;
constexpr uint8_t FLAG_5  = 0x20;
constexpr uint8_t FLAG_Z  = 0x40;
constexpr uint8_t FLAG_S  = 0x80;

struct Z80Tables {
    uint8_t szp[256];
    uint8_t parity[256];
    Z80Tables() {
        for (int i = 0; i < 256; ++i) {
            int bits = 0;
            for (int b = 0; b < 8; ++b) if (i & (1 << b)) ++bits;
            uint8_t p = (bits & 1) == 0 ? FLAG_PV : 0;
            parity[i] = p;
            uint8_t f = p | (i & (FLAG_S | FLAG_5 | FLAG_3));
            if (i == 0) f |= FLAG_Z;
            szp[i] = f;
        }
    }
};
const Z80Tables g_tbl;

inline uint8_t mem_read8(Z80CpuState& s, uint16_t addr) {
    uint32_t slot = addr >> 12;
    if (const uint8_t* p = s.ReadPages[slot]) {
        return p[addr & 0x0FFFu];
    }
    return s.SlowRead ? s.SlowRead(s.UserCtx, addr) : 0xFFu;
}

inline void mem_write8(Z80CpuState& s, uint16_t addr, uint8_t val) {
    uint32_t slot = addr >> 12;
    if (s.WritePages[slot] && !s.PageIsRom[slot]) {
        s.WritePages[slot][addr & 0x0FFFu] = val;
        if (s.OnSmcWrite) s.OnSmcWrite(s.UserCtx, addr);
        return;
    }
    if (s.SlowWrite) {
        s.SlowWrite(s.UserCtx, addr, val);
    }
}

inline uint16_t mem_read16(Z80CpuState& s, uint16_t addr) {
    uint8_t lo = mem_read8(s, addr);
    uint8_t hi = mem_read8(s, static_cast<uint16_t>(addr + 1));
    return static_cast<uint16_t>(lo | (hi << 8));
}

inline void mem_write16(Z80CpuState& s, uint16_t addr, uint16_t val) {
    mem_write8(s, addr, static_cast<uint8_t>(val & 0xFFu));
    mem_write8(s, static_cast<uint16_t>(addr + 1), static_cast<uint8_t>(val >> 8));
}

inline void push16(Z80CpuState& s, uint16_t val) {
    s.SP = static_cast<uint16_t>(s.SP - 2);
    mem_write16(s, s.SP, val);
}

inline uint16_t pop16(Z80CpuState& s) {
    uint16_t v = mem_read16(s, s.SP);
    s.SP = static_cast<uint16_t>(s.SP + 2);
    return v;
}

inline uint8_t* ptr_reg8(Z80CpuState& s, int idx) {
    switch (idx & 7) {
        case 0: return &s.B;
        case 1: return &s.C;
        case 2: return &s.D;
        case 3: return &s.E;
        case 4: return &s.H;
        case 5: return &s.L;
        case 7: return &s.A;
        default: return nullptr;
    }
}

inline uint16_t read_rr(const Z80CpuState& s, int rr, uint16_t hl_override) {
    switch (rr & 3) {
        case 0: return s.BC;
        case 1: return s.DE;
        case 2: return hl_override;
        default: return s.SP;
    }
}

inline void write_rr(Z80CpuState& s, int rr, uint16_t val, uint16_t* hl_override) {
    switch (rr & 3) {
        case 0: s.BC = val; break;
        case 1: s.DE = val; break;
        case 2: *hl_override = val; break;
        default: s.SP = val; break;
    }
}

inline uint16_t read_rr_push(const Z80CpuState& s, int rr, uint16_t hl_override) {
    switch (rr & 3) {
        case 0: return s.BC;
        case 1: return s.DE;
        case 2: return hl_override;
        default: return s.AF;
    }
}

inline void write_rr_pop(Z80CpuState& s, int rr, uint16_t val, uint16_t* hl_override) {
    switch (rr & 3) {
        case 0: s.BC = val; break;
        case 1: s.DE = val; break;
        case 2: *hl_override = val; break;
        default: s.AF = val; break;
    }
}

inline bool eval_cc(uint8_t f, int cc) {
    switch (cc & 7) {
        case 0: return (f & FLAG_Z) == 0;  // NZ
        case 1: return (f & FLAG_Z) != 0;  // Z
        case 2: return (f & FLAG_C) == 0;  // NC
        case 3: return (f & FLAG_C) != 0;  // C
        case 4: return (f & FLAG_PV) == 0; // PO
        case 5: return (f & FLAG_PV) != 0; // PE
        case 6: return (f & FLAG_S) == 0;  // P
        default: return (f & FLAG_S) != 0; // M
    }
}

inline uint8_t inc8(Z80CpuState& s, uint8_t v) {
    uint8_t r = static_cast<uint8_t>(v + 1);
    uint8_t f = (s.F & FLAG_C) | (r & (FLAG_S | FLAG_5 | FLAG_3));
    if (r == 0) f |= FLAG_Z;
    if ((v & 0x0Fu) == 0x0Fu) f |= FLAG_H;
    if (v == 0x7Fu) f |= FLAG_PV;
    s.F = f;
    return r;
}

inline uint8_t dec8(Z80CpuState& s, uint8_t v) {
    uint8_t r = static_cast<uint8_t>(v - 1);
    uint8_t f = (s.F & FLAG_C) | FLAG_N | (r & (FLAG_S | FLAG_5 | FLAG_3));
    if (r == 0) f |= FLAG_Z;
    if ((v & 0x0Fu) == 0) f |= FLAG_H;
    if (v == 0x80u) f |= FLAG_PV;
    s.F = f;
    return r;
}

inline void add8(Z80CpuState& s, uint8_t v, bool with_carry) {
    uint16_t c = (with_carry && (s.F & FLAG_C)) ? 1u : 0u;
    uint16_t a = s.A;
    uint16_t sum = a + v + c;
    uint8_t res = static_cast<uint8_t>(sum);
    uint8_t f = res & (FLAG_S | FLAG_5 | FLAG_3);
    if (res == 0) f |= FLAG_Z;
    if (((a ^ v ^ res) & 0x10u) != 0) f |= FLAG_H;
    if ((((a ^ ~v) & (a ^ res)) & 0x80u) != 0) f |= FLAG_PV;
    if (sum > 0xFFu) f |= FLAG_C;
    s.A = res;
    s.F = f;
}

inline void sub8(Z80CpuState& s, uint8_t v, bool with_carry, bool store_a = true) {
    uint16_t c = (with_carry && (s.F & FLAG_C)) ? 1u : 0u;
    uint16_t a = s.A;
    uint16_t diff = a - v - c;
    uint8_t res = static_cast<uint8_t>(diff);
    uint8_t f = FLAG_N | (res & (FLAG_S | FLAG_5 | FLAG_3));
    if (res == 0) f |= FLAG_Z;
    if (((a ^ v ^ res) & 0x10u) != 0) f |= FLAG_H;
    if ((((a ^ v) & (a ^ res)) & 0x80u) != 0) f |= FLAG_PV;
    if (diff > 0xFFu) f |= FLAG_C;
    if (!store_a) {
        f = (f & ~(FLAG_5 | FLAG_3)) | (v & (FLAG_5 | FLAG_3));
    } else {
        s.A = res;
    }
    s.F = f;
}

inline void alu_a(Z80CpuState& s, int op, uint8_t v) {
    switch (op & 7) {
        case 0: add8(s, v, false); break;
        case 1: add8(s, v, true); break;
        case 2: sub8(s, v, false, true); break;
        case 3: sub8(s, v, true, true); break;
        case 4: { // AND
            s.A &= v;
            s.F = g_tbl.szp[s.A] | FLAG_H;
            break;
        }
        case 5: { // XOR
            s.A ^= v;
            s.F = g_tbl.szp[s.A];
            break;
        }
        case 6: { // OR
            s.A |= v;
            s.F = g_tbl.szp[s.A];
            break;
        }
        case 7: { // CP
            sub8(s, v, false, false);
            break;
        }
    }
}

inline uint16_t add16(Z80CpuState& s, uint16_t lhs, uint16_t rhs) {
    uint32_t sum = static_cast<uint32_t>(lhs) + rhs;
    s.MemPtr = static_cast<uint16_t>(lhs + 1);
    uint8_t f = s.F & (FLAG_S | FLAG_Z | FLAG_PV);
    uint8_t hi = static_cast<uint8_t>((sum >> 8) & 0xFFu);
    f |= (hi & (FLAG_5 | FLAG_3));
    if (((lhs ^ rhs ^ sum) & 0x1000u) != 0) f |= FLAG_H;
    if (sum > 0xFFFFu) f |= FLAG_C;
    s.F = f;
    return static_cast<uint16_t>(sum);
}

inline uint16_t adc16(Z80CpuState& s, uint16_t lhs, uint16_t rhs) {
    uint32_t c = (s.F & FLAG_C) ? 1u : 0u;
    uint32_t sum = static_cast<uint32_t>(lhs) + rhs + c;
    uint16_t res = static_cast<uint16_t>(sum);
    s.MemPtr = static_cast<uint16_t>(lhs + 1);
    uint8_t hi = static_cast<uint8_t>(res >> 8);
    uint8_t f = hi & (FLAG_S | FLAG_5 | FLAG_3);
    if (res == 0) f |= FLAG_Z;
    if (((lhs ^ rhs ^ res) & 0x1000u) != 0) f |= FLAG_H;
    if ((((lhs ^ ~rhs) & (lhs ^ res)) & 0x8000u) != 0) f |= FLAG_PV;
    if (sum > 0xFFFFu) f |= FLAG_C;
    s.F = f;
    return res;
}

inline uint16_t sbc16(Z80CpuState& s, uint16_t lhs, uint16_t rhs) {
    uint32_t c = (s.F & FLAG_C) ? 1u : 0u;
    uint32_t diff = static_cast<uint32_t>(lhs) - rhs - c;
    uint16_t res = static_cast<uint16_t>(diff);
    s.MemPtr = static_cast<uint16_t>(lhs + 1);
    uint8_t hi = static_cast<uint8_t>(res >> 8);
    uint8_t f = FLAG_N | (hi & (FLAG_S | FLAG_5 | FLAG_3));
    if (res == 0) f |= FLAG_Z;
    if (((lhs ^ rhs ^ res) & 0x1000u) != 0) f |= FLAG_H;
    if ((((lhs ^ rhs) & (lhs ^ res)) & 0x8000u) != 0) f |= FLAG_PV;
    if (diff > 0xFFFFu) f |= FLAG_C;
    s.F = f;
    return res;
}

inline uint8_t shift_rot_cb(Z80CpuState& s, int op, uint8_t v) {
    uint8_t c_in = (s.F & FLAG_C) ? 1u : 0u;
    uint8_t c_out = 0;
    uint8_t res = v;
    switch (op & 7) {
        case 0: // RLC
            c_out = (v >> 7) & 1u;
            res = static_cast<uint8_t>((v << 1) | c_out);
            break;
        case 1: // RRC
            c_out = v & 1u;
            res = static_cast<uint8_t>((v >> 1) | (c_out << 7));
            break;
        case 2: // RL
            c_out = (v >> 7) & 1u;
            res = static_cast<uint8_t>((v << 1) | c_in);
            break;
        case 3: // RR
            c_out = v & 1u;
            res = static_cast<uint8_t>((v >> 1) | (c_in << 7));
            break;
        case 4: // SLA
            c_out = (v >> 7) & 1u;
            res = static_cast<uint8_t>(v << 1);
            break;
        case 5: // SRA
            c_out = v & 1u;
            res = static_cast<uint8_t>((v >> 1) | (v & 0x80u));
            break;
        case 6: // SLL (undocumented)
            c_out = (v >> 7) & 1u;
            res = static_cast<uint8_t>((v << 1) | 1u);
            break;
        case 7: // SRL
            c_out = v & 1u;
            res = static_cast<uint8_t>(v >> 1);
            break;
    }
    s.F = g_tbl.szp[res] | c_out;
    return res;
}

uint32_t exec_cb(Z80CpuState& s, bool has_idx, uint16_t idx_addr) {
    uint8_t op = mem_read8(s, s.PC++);
    int x = op >> 6;
    int y = (op >> 3) & 7;
    int z = op & 7;
    uint32_t t = has_idx ? 23u : (z == 6 ? 15u : 8u);

    auto read_operand = [&]() -> uint8_t {
        if (has_idx) return mem_read8(s, idx_addr);
        if (z == 6) return mem_read8(s, s.HL);
        return *ptr_reg8(s, z);
    };
    auto write_operand = [&](uint8_t v) {
        if (has_idx) {
            mem_write8(s, idx_addr, v);
            if (z != 6) *ptr_reg8(s, z) = v;
        } else if (z == 6) {
            mem_write8(s, s.HL, v);
        } else {
            *ptr_reg8(s, z) = v;
        }
    };

    uint8_t val = read_operand();
    if (x == 0) {
        write_operand(shift_rot_cb(s, y, val));
    } else if (x == 1) { // BIT y, r
        if (!has_idx && z == 6) t = 12u;
        else if (has_idx) t = 20u;
        uint8_t masked = val & static_cast<uint8_t>(1u << y);
        uint8_t f = (s.F & FLAG_C) | FLAG_H;
        if (masked == 0) f |= (FLAG_Z | FLAG_PV);
        if (y == 7 && (val & 0x80u)) f |= FLAG_S;
        if (has_idx || z == 6) {
            uint16_t src_addr = has_idx ? idx_addr : s.MemPtr;
            f |= static_cast<uint8_t>((src_addr >> 8) & (FLAG_5 | FLAG_3));
        } else {
            f |= (val & (FLAG_5 | FLAG_3));
        }
        s.F = f;
    } else if (x == 2) { // RES
        write_operand(static_cast<uint8_t>(val & ~(1u << y)));
    } else { // SET
        write_operand(static_cast<uint8_t>(val | (1u << y)));
    }
    return t;
}

uint32_t exec_ed(Z80CpuState& s) {
    uint8_t op = mem_read8(s, s.PC++);
    s.R = static_cast<uint8_t>((s.R & 0x80u) | ((s.R + 1) & 0x7Fu));

    // Z80N (Spectrum Next) extended instructions
    if (s.IsZ80N) {
        switch (op) {
            case 0x23: { // SWAPNIB
                s.A = static_cast<uint8_t>((s.A << 4) | (s.A >> 4));
                return 8;
            }
            case 0x24: { // MIRROR A
                uint8_t v = s.A, r = 0;
                for (int i = 0; i < 8; ++i) r = static_cast<uint8_t>((r << 1) | ((v >> i) & 1u));
                s.A = r;
                return 8;
            }
            case 0x27: { // TEST n
                uint8_t n = mem_read8(s, s.PC++);
                uint8_t r = s.A & n;
                s.F = g_tbl.szp[r] | FLAG_H;
                return 11;
            }
            case 0x28: { // BSLA DE, B
                uint8_t sh = s.B & 0x1Fu;
                s.DE = (sh < 16) ? static_cast<uint16_t>(s.DE << sh) : 0;
                return 8;
            }
            case 0x29: { // BSRA DE, B
                uint8_t sh = s.B & 0x1Fu;
                int16_t sd = static_cast<int16_t>(s.DE);
                s.DE = static_cast<uint16_t>(sh < 16 ? (sd >> sh) : (sd < 0 ? -1 : 0));
                return 8;
            }
            case 0x2A: { // BSRL DE, B
                uint8_t sh = s.B & 0x1Fu;
                s.DE = (sh < 16) ? static_cast<uint16_t>(s.DE >> sh) : 0;
                return 8;
            }
            case 0x2B: { // BSRF DE, B
                uint8_t sh = s.B & 0x1Fu;
                if (sh == 0) break;
                uint32_t v = (static_cast<uint32_t>(s.DE) | 0xFFFF0000u) >> std::min<uint8_t>(sh, 16);
                s.DE = static_cast<uint16_t>(v);
                return 8;
            }
            case 0x2C: { // BRLC DE, B
                uint8_t sh = s.B & 0x0Fu;
                s.DE = static_cast<uint16_t>((s.DE << sh) | (s.DE >> ((16 - sh) & 15)));
                return 8;
            }
            case 0x30: { // MUL D, E
                s.DE = static_cast<uint16_t>(static_cast<uint16_t>(s.D) * static_cast<uint16_t>(s.E));
                return 8;
            }
            case 0x31: s.HL = static_cast<uint16_t>(s.HL + s.A); return 8;
            case 0x32: s.DE = static_cast<uint16_t>(s.DE + s.A); return 8;
            case 0x33: s.BC = static_cast<uint16_t>(s.BC + s.A); return 8;
            case 0x34: { uint16_t nn = mem_read16(s, s.PC); s.PC += 2; s.HL = static_cast<uint16_t>(s.HL + nn); return 16; }
            case 0x35: { uint16_t nn = mem_read16(s, s.PC); s.PC += 2; s.DE = static_cast<uint16_t>(s.DE + nn); return 16; }
            case 0x36: { uint16_t nn = mem_read16(s, s.PC); s.PC += 2; s.BC = static_cast<uint16_t>(s.BC + nn); return 16; }
            case 0x8A: { // PUSH nn (big-endian in Next)
                uint8_t hi = mem_read8(s, s.PC++);
                uint8_t lo = mem_read8(s, s.PC++);
                push16(s, static_cast<uint16_t>((hi << 8) | lo));
                return 23;
            }
            case 0x90: { // OUTINB
                uint8_t v = mem_read8(s, s.HL++);
                if (s.PortOut) s.PortOut(s.UserCtx, s.BC, v);
                return 16;
            }
            case 0x91: { // NEXTREG reg, n
                uint8_t reg = mem_read8(s, s.PC++);
                uint8_t val = mem_read8(s, s.PC++);
                if (s.NextRegWrite) s.NextRegWrite(s.UserCtx, reg, val);
                return 20;
            }
            case 0x92: { // NEXTREG reg, A
                uint8_t reg = mem_read8(s, s.PC++);
                if (s.NextRegWrite) s.NextRegWrite(s.UserCtx, reg, s.A);
                return 17;
            }
            case 0x93: { // PIXELDN
                uint16_t hl = s.HL;
                if ((hl & 0x0700u) != 0x0700u) hl += 0x0100u;
                else if ((hl & 0x00E0u) != 0x00E0u) hl = (hl & 0xF8FFu) + 0x0020u;
                else hl = (hl & 0xF81Fu) + 0x0800u;
                s.HL = hl;
                return 8;
            }
            case 0x94: { // PIXELAD
                uint16_t y = s.D, x = s.E;
                s.HL = static_cast<uint16_t>(0x4000u | ((y & 0xC0u) << 5) | ((y & 0x07u) << 8) | ((y & 0x38u) << 2) | (x >> 3));
                return 8;
            }
            case 0x95: { // SETAE
                s.A = static_cast<uint8_t>(0x80u >> (s.E & 7u));
                return 8;
            }
            case 0x98: { // JP (C)
                uint8_t v = s.PortIn ? s.PortIn(s.UserCtx, s.BC) : 0xFFu;
                s.PC = static_cast<uint16_t>((s.PC & 0xC000u) | (static_cast<uint16_t>(v) << 6));
                return 13;
            }
            case 0xA4: { // LDIX
                uint8_t v = mem_read8(s, s.HL++);
                if (v != s.A) mem_write8(s, s.DE, v);
                s.DE++; s.BC--;
                return 16;
            }
            case 0xA5: { // LDWS
                uint8_t v = mem_read8(s, s.HL++);
                mem_write8(s, s.DE, v);
                s.D++;
                return 14;
            }
            case 0xAC: { // LDDX
                uint8_t v = mem_read8(s, s.HL--);
                if (v != s.A) mem_write8(s, s.DE, v);
                s.DE++; s.BC--;
                return 16;
            }
            case 0xB4: { // LDIRX
                uint8_t v = mem_read8(s, s.HL++);
                if (v != s.A) mem_write8(s, s.DE, v);
                s.DE++; s.BC--;
                if (s.BC != 0) { s.PC -= 2; return 21; }
                return 16;
            }
            case 0xB7: { // LDPIRX
                uint16_t src = static_cast<uint16_t>((s.HL & ~7u) | (s.E & 7u));
                uint8_t v = mem_read8(s, src);
                if (v != s.A) mem_write8(s, s.DE, v);
                s.DE++; s.BC--;
                if (s.BC != 0) { s.PC -= 2; return 21; }
                return 16;
            }
            case 0xBC: { // LDDRX
                uint8_t v = mem_read8(s, s.HL--);
                if (v != s.A) mem_write8(s, s.DE, v);
                s.DE++; s.BC--;
                if (s.BC != 0) { s.PC -= 2; return 21; }
                return 16;
            }
            default: break;
        }
    }

    int x = op >> 6;
    int y = (op >> 3) & 7;
    int z = op & 7;

    if (x == 1) {
        switch (z) {
            case 0: { // IN r, (C)
                uint8_t v = s.PortIn ? s.PortIn(s.UserCtx, s.BC) : 0xFFu;
                if (y != 6) *ptr_reg8(s, y) = v;
                s.F = (s.F & FLAG_C) | g_tbl.szp[v];
                return 12;
            }
            case 1: { // OUT (C), r
                uint8_t v = (y == 6) ? 0u : *ptr_reg8(s, y);
                if (s.PortOut) s.PortOut(s.UserCtx, s.BC, v);
                return 12;
            }
            case 2: { // SBC/ADC HL, rr
                uint16_t rhs = read_rr(s, y >> 1, s.HL);
                s.HL = (y & 1) ? adc16(s, s.HL, rhs) : sbc16(s, s.HL, rhs);
                return 15;
            }
            case 3: { // LD (nn), rr / LD rr, (nn)
                uint16_t nn = mem_read16(s, s.PC);
                s.PC += 2;
                s.MemPtr = static_cast<uint16_t>(nn + 1);
                if (y & 1) write_rr(s, y >> 1, mem_read16(s, nn), &s.HL);
                else       mem_write16(s, nn, read_rr(s, y >> 1, s.HL));
                return 20;
            }
            case 4: { // NEG
                uint8_t old_a = s.A;
                s.A = 0;
                sub8(s, old_a, false, true);
                return 8;
            }
            case 5: { // RETN / RETI
                s.IFF1 = s.IFF2;
                s.PC = pop16(s);
                return 14;
            }
            case 6: { // IM 0/1/2
                static const uint8_t im_map[8] = {0, 0, 1, 2, 0, 0, 1, 2};
                s.IM = im_map[y];
                return 8;
            }
            case 7: {
                switch (y) {
                    case 0: s.I = s.A; return 9;
                    case 1: s.R = s.A; return 9;
                    case 2: s.A = s.I; s.F = (s.F & FLAG_C) | (g_tbl.szp[s.A] & ~FLAG_PV) | (s.IFF2 ? FLAG_PV : 0); return 9;
                    case 3: s.A = s.R; s.F = (s.F & FLAG_C) | (g_tbl.szp[s.A] & ~FLAG_PV) | (s.IFF2 ? FLAG_PV : 0); return 9;
                    case 4: { // RRD
                        uint8_t m = mem_read8(s, s.HL);
                        uint8_t new_m = static_cast<uint8_t>((s.A << 4) | (m >> 4));
                        s.A = static_cast<uint8_t>((s.A & 0xF0u) | (m & 0x0Fu));
                        mem_write8(s, s.HL, new_m);
                        s.F = (s.F & FLAG_C) | g_tbl.szp[s.A];
                        return 18;
                    }
                    case 5: { // RLD
                        uint8_t m = mem_read8(s, s.HL);
                        uint8_t new_m = static_cast<uint8_t>((m << 4) | (s.A & 0x0Fu));
                        s.A = static_cast<uint8_t>((s.A & 0xF0u) | (m >> 4));
                        mem_write8(s, s.HL, new_m);
                        s.F = (s.F & FLAG_C) | g_tbl.szp[s.A];
                        return 18;
                    }
                    default: return 8;
                }
            }
        }
    } else if (x == 2 && y >= 4) {
        bool repeat = (y >= 6);
        int step_dir = (y & 1) ? -1 : 1;
        switch (z) {
            case 0: { // LDI / LDD / LDIR / LDDR
                uint8_t v = mem_read8(s, s.HL);
                mem_write8(s, s.DE, v);
                s.HL = static_cast<uint16_t>(s.HL + step_dir);
                s.DE = static_cast<uint16_t>(s.DE + step_dir);
                s.BC = static_cast<uint16_t>(s.BC - 1);
                uint8_t n = static_cast<uint8_t>(s.A + v);
                uint8_t f = (s.F & (FLAG_S | FLAG_Z | FLAG_C)) | (n & FLAG_3) | ((n & 0x02u) ? FLAG_5 : 0);
                if (s.BC != 0) f |= FLAG_PV;
                s.F = f;
                if (repeat && s.BC != 0) {
                    s.PC -= 2;
                    return 21;
                }
                return 16;
            }
            case 1: { // CPI / CPD / CPIR / CPDR
                uint8_t v = mem_read8(s, s.HL);
                s.HL = static_cast<uint16_t>(s.HL + step_dir);
                s.BC = static_cast<uint16_t>(s.BC - 1);
                uint8_t diff = static_cast<uint8_t>(s.A - v);
                uint8_t h = ((s.A ^ v ^ diff) & 0x10u) ? FLAG_H : 0;
                uint8_t n = static_cast<uint8_t>(diff - (h ? 1 : 0));
                uint8_t f = (s.F & FLAG_C) | FLAG_N | h | (diff & FLAG_S) | (diff == 0 ? FLAG_Z : 0) |
                            (n & FLAG_3) | ((n & 0x02u) ? FLAG_5 : 0) | (s.BC != 0 ? FLAG_PV : 0);
                s.F = f;
                if (repeat && s.BC != 0 && diff != 0) {
                    s.PC -= 2;
                    return 21;
                }
                return 16;
            }
            case 2: { // INI / IND / INIR / INDR
                uint8_t v = s.PortIn ? s.PortIn(s.UserCtx, s.BC) : 0xFFu;
                mem_write8(s, s.HL, v);
                s.HL = static_cast<uint16_t>(s.HL + step_dir);
                s.B = dec8(s, s.B);
                if (repeat && s.B != 0) {
                    s.PC -= 2;
                    return 21;
                }
                return 16;
            }
            case 3: { // OUTI / OUTD / OTIR / OTDR
                uint8_t v = mem_read8(s, s.HL);
                s.HL = static_cast<uint16_t>(s.HL + step_dir);
                s.B = dec8(s, s.B);
                if (s.PortOut) s.PortOut(s.UserCtx, s.BC, v);
                if (repeat && s.B != 0) {
                    s.PC -= 2;
                    return 21;
                }
                return 16;
            }
            default: break;
        }
    }
    return 8;
}

uint32_t exec_single_internal(Z80CpuState& s) {
    if (s.Halted) {
        return 4;
    }

    uint16_t* idx_reg = &s.HL;
    bool has_idx = false;
    uint8_t prefix = 0;

    uint8_t op = mem_read8(s, s.PC++);
    s.R = static_cast<uint8_t>((s.R & 0x80u) | ((s.R + 1) & 0x7Fu));

    while (op == 0xDDu || op == 0xFDu) {
        has_idx = true;
        prefix = op;
        idx_reg = (op == 0xDDu) ? &s.IX : &s.IY;
        op = mem_read8(s, s.PC++);
        s.R = static_cast<uint8_t>((s.R & 0x80u) | ((s.R + 1) & 0x7Fu));
    }

    if (op == 0xCBu) {
        uint16_t addr = 0;
        if (has_idx) {
            int8_t d = static_cast<int8_t>(mem_read8(s, s.PC++));
            addr = static_cast<uint16_t>(*idx_reg + d);
            s.MemPtr = addr;
        }
        return exec_cb(s, has_idx, addr);
    }

    if (op == 0xEDu) {
        return exec_ed(s);
    }

    auto read_r_idx = [&](int r, uint32_t& extra_t) -> uint8_t {
        if (r == 6) {
            if (has_idx) {
                int8_t d = static_cast<int8_t>(mem_read8(s, s.PC++));
                uint16_t a = static_cast<uint16_t>(*idx_reg + d);
                s.MemPtr = a;
                extra_t += 11;
                return mem_read8(s, a);
            }
            extra_t += 3;
            return mem_read8(s, s.HL);
        }
        if (has_idx && (r == 4 || r == 5)) {
            return (r == 4) ? static_cast<uint8_t>(*idx_reg >> 8) : static_cast<uint8_t>(*idx_reg & 0xFFu);
        }
        return *ptr_reg8(s, r);
    };

    auto write_r_idx = [&](int r, uint8_t val, uint32_t& extra_t, bool force_hl_real = false) {
        if (r == 6) {
            if (has_idx) {
                int8_t d = static_cast<int8_t>(mem_read8(s, s.PC++));
                uint16_t a = static_cast<uint16_t>(*idx_reg + d);
                s.MemPtr = a;
                extra_t += 11;
                mem_write8(s, a, val);
                return;
            }
            extra_t += 3;
            mem_write8(s, s.HL, val);
            return;
        }
        if (!force_hl_real && has_idx && (r == 4 || r == 5)) {
            if (r == 4) *idx_reg = static_cast<uint16_t>((*idx_reg & 0x00FFu) | (static_cast<uint16_t>(val) << 8));
            else        *idx_reg = static_cast<uint16_t>((*idx_reg & 0xFF00u) | val);
            return;
        }
        *ptr_reg8(s, r) = val;
    };

    int x = op >> 6;
    int y = (op >> 3) & 7;
    int z = op & 7;
    uint32_t t = has_idx ? 4u : 0u;

    if (x == 1) { // LD r, r' or HALT
        if (y == 6 && z == 6) {
            s.Halted = 1;
            return 4;
        }
        if (has_idx && (y == 6 || z == 6)) {
            int8_t d = static_cast<int8_t>(mem_read8(s, s.PC++));
            uint16_t a = static_cast<uint16_t>(*idx_reg + d);
            s.MemPtr = a;
            if (y == 6) {
                mem_write8(s, a, *ptr_reg8(s, z)); // note: LD (IX+d), H uses real H
            } else {
                *ptr_reg8(s, y) = mem_read8(s, a); // note: LD H, (IX+d) writes real H
            }
            return 19;
        }
        uint32_t extra = 0;
        uint8_t v = read_r_idx(z, extra);
        write_r_idx(y, v, extra, false);
        return 4 + t + extra;
    }

    if (x == 2) { // ALU A, r
        uint32_t extra = 0;
        uint8_t v = read_r_idx(z, extra);
        alu_a(s, y, v);
        return 4 + t + extra;
    }

    if (x == 0) {
        switch (z) {
            case 0: {
                switch (y) {
                    case 0: return 4; // NOP
                    case 1: std::swap(s.AF, s.AF_); return 4; // EX AF, AF'
                    case 2: { // DJNZ
                        int8_t e = static_cast<int8_t>(mem_read8(s, s.PC++));
                        s.B = static_cast<uint8_t>(s.B - 1);
                        if (s.B != 0) {
                            s.PC = static_cast<uint16_t>(s.PC + e);
                            s.MemPtr = s.PC;
                            return 13;
                        }
                        return 8;
                    }
                    case 3: { // JR e
                        int8_t e = static_cast<int8_t>(mem_read8(s, s.PC++));
                        s.PC = static_cast<uint16_t>(s.PC + e);
                        s.MemPtr = s.PC;
                        return 12;
                    }
                    default: { // JR cc, e
                        int8_t e = static_cast<int8_t>(mem_read8(s, s.PC++));
                        if (eval_cc(s.F, y - 4)) {
                            s.PC = static_cast<uint16_t>(s.PC + e);
                            s.MemPtr = s.PC;
                            return 12;
                        }
                        return 7;
                    }
                }
            }
            case 1: {
                if ((y & 1) == 0) { // LD rr, nn
                    uint16_t nn = mem_read16(s, s.PC);
                    s.PC += 2;
                    write_rr(s, y >> 1, nn, idx_reg);
                    return 10 + t;
                } else { // ADD HL/IX/IY, rr
                    uint16_t rhs = read_rr(s, y >> 1, *idx_reg);
                    *idx_reg = add16(s, *idx_reg, rhs);
                    return 11 + t;
                }
            }
            case 2: {
                switch (y) {
                    case 0: mem_write8(s, s.BC, s.A); s.MemPtr = static_cast<uint16_t>((s.A << 8) | ((s.BC + 1) & 0xFF)); return 7;
                    case 1: s.A = mem_read8(s, s.BC); s.MemPtr = static_cast<uint16_t>(s.BC + 1); return 7;
                    case 2: mem_write8(s, s.DE, s.A); s.MemPtr = static_cast<uint16_t>((s.A << 8) | ((s.DE + 1) & 0xFF)); return 7;
                    case 3: s.A = mem_read8(s, s.DE); s.MemPtr = static_cast<uint16_t>(s.DE + 1); return 7;
                    case 4: { uint16_t nn = mem_read16(s, s.PC); s.PC += 2; mem_write16(s, nn, *idx_reg); s.MemPtr = nn + 1; return 16 + t; }
                    case 5: { uint16_t nn = mem_read16(s, s.PC); s.PC += 2; *idx_reg = mem_read16(s, nn); s.MemPtr = nn + 1; return 16 + t; }
                    case 6: { uint16_t nn = mem_read16(s, s.PC); s.PC += 2; mem_write8(s, nn, s.A); s.MemPtr = static_cast<uint16_t>((s.A << 8) | ((nn + 1) & 0xFF)); return 13; }
                    default:{ uint16_t nn = mem_read16(s, s.PC); s.PC += 2; s.A = mem_read8(s, nn); s.MemPtr = nn + 1; return 13; }
                }
            }
            case 3: {
                if ((y & 1) == 0) write_rr(s, y >> 1, static_cast<uint16_t>(read_rr(s, y >> 1, *idx_reg) + 1), idx_reg);
                else              write_rr(s, y >> 1, static_cast<uint16_t>(read_rr(s, y >> 1, *idx_reg) - 1), idx_reg);
                return 6 + t;
            }
            case 4: { // INC r
                uint32_t extra = 0;
                if (y == 6) {
                    uint16_t addr = s.HL;
                    if (has_idx) {
                        int8_t d = static_cast<int8_t>(mem_read8(s, s.PC++));
                        addr = static_cast<uint16_t>(*idx_reg + d);
                        extra = 19;
                    } else extra = 7;
                    mem_write8(s, addr, inc8(s, mem_read8(s, addr)));
                } else {
                    uint8_t v = read_r_idx(y, extra);
                    write_r_idx(y, inc8(s, v), extra);
                }
                return 4 + t + extra;
            }
            case 5: { // DEC r
                uint32_t extra = 0;
                if (y == 6) {
                    uint16_t addr = s.HL;
                    if (has_idx) {
                        int8_t d = static_cast<int8_t>(mem_read8(s, s.PC++));
                        addr = static_cast<uint16_t>(*idx_reg + d);
                        extra = 19;
                    } else extra = 7;
                    mem_write8(s, addr, dec8(s, mem_read8(s, addr)));
                } else {
                    uint8_t v = read_r_idx(y, extra);
                    write_r_idx(y, dec8(s, v), extra);
                }
                return 4 + t + extra;
            }
            case 6: { // LD r, n
                if (y == 6) {
                    uint16_t addr = s.HL;
                    if (has_idx) {
                        int8_t d = static_cast<int8_t>(mem_read8(s, s.PC++));
                        addr = static_cast<uint16_t>(*idx_reg + d);
                    }
                    uint8_t n = mem_read8(s, s.PC++);
                    mem_write8(s, addr, n);
                    return has_idx ? 19u : 10u;
                }
                uint8_t n = mem_read8(s, s.PC++);
                uint32_t extra = 0;
                write_r_idx(y, n, extra);
                return 7 + t;
            }
            case 7: {
                switch (y) {
                    case 0: { // RLCA
                        uint8_t c = (s.A >> 7) & 1u;
                        s.A = static_cast<uint8_t>((s.A << 1) | c);
                        s.F = (s.F & (FLAG_S | FLAG_Z | FLAG_PV)) | c | (s.A & (FLAG_5 | FLAG_3));
                        return 4;
                    }
                    case 1: { // RRCA
                        uint8_t c = s.A & 1u;
                        s.A = static_cast<uint8_t>((s.A >> 1) | (c << 7));
                        s.F = (s.F & (FLAG_S | FLAG_Z | FLAG_PV)) | c | (s.A & (FLAG_5 | FLAG_3));
                        return 4;
                    }
                    case 2: { // RLA
                        uint8_t c = (s.A >> 7) & 1u;
                        s.A = static_cast<uint8_t>((s.A << 1) | (s.F & FLAG_C));
                        s.F = (s.F & (FLAG_S | FLAG_Z | FLAG_PV)) | c | (s.A & (FLAG_5 | FLAG_3));
                        return 4;
                    }
                    case 3: { // RRA
                        uint8_t c = s.A & 1u;
                        s.A = static_cast<uint8_t>((s.A >> 1) | ((s.F & FLAG_C) << 7));
                        s.F = (s.F & (FLAG_S | FLAG_Z | FLAG_PV)) | c | (s.A & (FLAG_5 | FLAG_3));
                        return 4;
                    }
                    case 4: { // DAA
                        uint8_t a = s.A, corr = 0, c = s.F & FLAG_C;
                        if ((s.F & FLAG_H) || ((a & 0x0Fu) > 9u)) corr |= 0x06u;
                        if (c || (a > 0x99u)) { corr |= 0x60u; c = FLAG_C; }
                        uint8_t res = (s.F & FLAG_N) ? static_cast<uint8_t>(a - corr) : static_cast<uint8_t>(a + corr);
                        uint8_t h = ((a ^ res) & 0x10u) ? FLAG_H : 0;
                        s.A = res;
                        s.F = (s.F & FLAG_N) | g_tbl.szp[res] | c | h;
                        return 4;
                    }
                    case 5: { // CPL
                        s.A = static_cast<uint8_t>(~s.A);
                        s.F = (s.F & (FLAG_S | FLAG_Z | FLAG_PV | FLAG_C)) | FLAG_H | FLAG_N | (s.A & (FLAG_5 | FLAG_3));
                        return 4;
                    }
                    case 6: { // SCF
                        s.F = (s.F & (FLAG_S | FLAG_Z | FLAG_PV)) | FLAG_C | (s.A & (FLAG_5 | FLAG_3));
                        return 4;
                    }
                    default: { // CCF
                        uint8_t c = s.F & FLAG_C;
                        s.F = (s.F & (FLAG_S | FLAG_Z | FLAG_PV)) | (c ? FLAG_H : FLAG_C) | (s.A & (FLAG_5 | FLAG_3));
                        return 4;
                    }
                }
            }
        }
    }

    // x == 3
    switch (z) {
        case 0: { // RET cc
            if (eval_cc(s.F, y)) {
                s.PC = pop16(s);
                s.MemPtr = s.PC;
                return 11;
            }
            return 5;
        }
        case 1: {
            if ((y & 1) == 0) {
                write_rr_pop(s, y >> 1, pop16(s), idx_reg);
                return 10 + t;
            }
            switch (y >> 1) {
                case 0: s.PC = pop16(s); s.MemPtr = s.PC; return 10; // RET
                case 1: std::swap(s.BC, s.BC_); std::swap(s.DE, s.DE_); std::swap(s.HL, s.HL_); return 4; // EXX
                case 2: s.PC = *idx_reg; return 4 + t; // JP (HL/IX/IY)
                default: s.SP = *idx_reg; return 6 + t; // LD SP, HL/IX/IY
            }
        }
        case 2: { // JP cc, nn
            uint16_t nn = mem_read16(s, s.PC);
            s.PC += 2;
            s.MemPtr = nn;
            if (eval_cc(s.F, y)) s.PC = nn;
            return 10;
        }
        case 3: {
            switch (y) {
                case 0: { uint16_t nn = mem_read16(s, s.PC); s.PC = nn; s.MemPtr = nn; return 10; } // JP nn
                case 2: { uint8_t n = mem_read8(s, s.PC++); uint16_t port = static_cast<uint16_t>((s.A << 8) | n); if (s.PortOut) s.PortOut(s.UserCtx, port, s.A); return 11; } // OUT (n), A
                case 3: { uint8_t n = mem_read8(s, s.PC++); uint16_t port = static_cast<uint16_t>((s.A << 8) | n); s.A = s.PortIn ? s.PortIn(s.UserCtx, port) : 0xFFu; return 11; } // IN A, (n)
                case 4: { uint16_t spv = mem_read16(s, s.SP); mem_write16(s, s.SP, *idx_reg); *idx_reg = spv; s.MemPtr = spv; return 19 + t; } // EX (SP), HL
                case 5: std::swap(s.DE, s.HL); return 4; // EX DE, HL
                case 6: s.IFF1 = s.IFF2 = 0; return 4; // DI
                default: s.IFF1 = s.IFF2 = 1; return 4; // EI
            }
        }
        case 4: { // CALL cc, nn
            uint16_t nn = mem_read16(s, s.PC);
            s.PC += 2;
            s.MemPtr = nn;
            if (eval_cc(s.F, y)) {
                push16(s, s.PC);
                s.PC = nn;
                return 17;
            }
            return 10;
        }
        case 5: {
            if ((y & 1) == 0) {
                push16(s, read_rr_push(s, y >> 1, *idx_reg));
                return 11 + t;
            } else if (y == 1) { // CALL nn
                uint16_t nn = mem_read16(s, s.PC);
                s.PC += 2;
                s.MemPtr = nn;
                push16(s, s.PC);
                s.PC = nn;
                return 17;
            }
            return 8;
        }
        case 6: { // ALU A, n
            uint8_t n = mem_read8(s, s.PC++);
            alu_a(s, y, n);
            return 7;
        }
        case 7: { // RST y*8
            push16(s, s.PC);
            s.PC = static_cast<uint16_t>(y * 8);
            s.MemPtr = s.PC;
            return 11;
        }
    }
    return 4;
}

inline void inc_r(Z80CpuState& s, uint32_t amount = 1u) {
    s.R = static_cast<uint8_t>((s.R & 0x80u) | ((s.R + amount) & 0x7Fu));
}

} // namespace

StormZ80Compiler::StormZ80Compiler() : blocks_(kBlockSlots) {
    std::memset(l1_table_, 0, sizeof(l1_table_));
    std::memset(l1_bank_gen_, 0, sizeof(l1_bank_gen_));
    op_arena_.reserve(262144u);
    jit_.init(2 * 1024 * 1024);
}

StormZ80Compiler::~StormZ80Compiler() {
    jit_.shutdown();
}

void StormZ80Compiler::reset() {
    invalidate_all();
    compiled_blocks_ = 0;
    native_jit_blocks_ = 0;
    cache_hits_ = 0;
    cache_misses_ = 0;
    smc_invalidations_ = 0;
    ro_rom_hits_ = 0;
    instructions_retired_ = 0;
}

void StormZ80Compiler::set_mode(int mode) {
    mode_ = storm_spectrum_resolve_jit_mode(mode);
    invalidate_all();
}

void StormZ80Compiler::invalidate_all() {
    for (auto& b : blocks_) {
        b.valid = 0;
        b.ops_offset = 0;
        b.ops_count = 0;
        b.native_fn = nullptr;
    }
    std::memset(l1_table_, 0, sizeof(l1_table_));
    std::memset(l1_bank_gen_, 0, sizeof(l1_bank_gen_));
    op_arena_.clear();
    dirty_bitmap_.fill(0);
    jit_.reset_cache();
}

void StormZ80Compiler::invalidate_range(uint16_t addr, uint16_t len) {
    if (len == 0) return;
    uint32_t end = std::min<uint32_t>(65536u, static_cast<uint32_t>(addr) + len);
    for (uint32_t a = addr; a < end; a += 64u) {
        uint32_t line = (a >> 6) & 1023u;
        uint32_t word = line >> 6;
        uint32_t bit = line & 63u;
        dirty_bitmap_[word] |= (1ULL << bit);
    }
    // Invalidate overlapping start blocks
    uint32_t back = (addr >= 64u) ? (addr - 64u) : 0u;
    for (uint32_t pc = back; pc < end; ++pc) {
        if (blocks_[pc].valid && blocks_[pc].end_pc > addr) {
            blocks_[pc].valid = 0;
            blocks_[pc].native_fn = nullptr;
            l1_table_[pc] = nullptr;
            ++smc_invalidations_;
        }
    }
}

bool StormZ80Compiler::is_rom_cached(Z80CpuState& s, uint16_t pc) {
    for (int i = 0; i < 4; ++i) {
        auto& slot = s.RoCache[i];
        if (slot.valid && slot.bank_gen == s.BankGeneration && pc >= slot.start_addr && pc < slot.end_addr) {
            ++ro_rom_hits_;
            return true;
        }
    }
    uint32_t page = pc >> 12;
    if (s.PageIsRom[page]) {
        uint32_t idx = (s.RoCursor++) & 3u;
        s.RoCache[idx] = { static_cast<uint16_t>(page << 12), static_cast<uint16_t>((page + 1) << 12), s.BankGeneration, 1 };
        return true;
    }
    return false;
}

const CompiledBlock* StormZ80Compiler::get_or_compile_block(Z80CpuState& s, uint16_t pc) {
    const uint32_t slot_tag = s.PageBankIds[pc >> 12] ^ (s.BankGeneration << 16);
    if (CompiledBlock* fast_blk = l1_table_[pc]) {
        if (l1_bank_gen_[pc] == slot_tag && fast_blk->valid) {
            ++cache_hits_;
            return fast_blk;
        }
    }
    CompiledBlock& blk = blocks_[pc];
    if (blk.valid && blk.bank_tag == slot_tag) {
        l1_table_[pc] = &blk;
        l1_bank_gen_[pc] = slot_tag;
        ++cache_hits_;
        return &blk;
    }
    ++cache_misses_;

    // Prevent unbounded arena growth under heavy self-modifying code
    if (op_arena_.size() + 64u > 2097152u) {
        invalidate_all();
    }

    const uint32_t ops_start = static_cast<uint32_t>(op_arena_.size());
    uint16_t ops_count = 0;
    uint32_t tstates_hint = 0;

    uint16_t cur = pc;
    uint32_t page_end = (static_cast<uint32_t>(cur) & 0xF000u) + 0x1000u;

    bool stop = false;
    while (!stop && ops_count < 48u && static_cast<uint32_t>(cur) < page_end) {
        uint8_t op = mem_read8(s, cur);
        DecodedOp dop{};
        dop.pc = cur;
        dop.len = 1;
        dop.base_t = 4;
        dop.kind = IrKind::Standard;

        int x = op >> 6;
        int y = (op >> 3) & 7;
        int z = op & 7;

        auto fits_page = [&](uint8_t len) -> bool {
            return (static_cast<uint32_t>(cur) + len) <= page_end;
        };

        if (op == 0x00u) {
            dop.kind = IrKind::Nop;
            dop.base_t = 4;
        } else if (op == 0x08u) {
            dop.kind = IrKind::ExAfAf;
            dop.base_t = 4;
        } else if (op == 0xEBu) {
            dop.kind = IrKind::ExDeHl;
            dop.base_t = 4;
        } else if (op == 0xD9u) {
            dop.kind = IrKind::Exx;
            dop.base_t = 4;
        } else if (op == 0x76u) {
            dop.kind = IrKind::Halt;
            dop.base_t = 4;
            stop = true;
        } else if (x == 1 && y != 6 && z != 6) {
            dop.kind = IrKind::LdR_R;
            dop.op0 = static_cast<uint8_t>(y);
            dop.op1 = static_cast<uint8_t>(z);
            dop.base_t = 4;
        } else if (x == 1 && z == 6 && y != 6) {
            dop.kind = IrKind::LdR_HL;
            dop.op0 = static_cast<uint8_t>(y);
            dop.base_t = 7;
        } else if (x == 1 && y == 6 && z != 6) {
            dop.kind = IrKind::LdHL_R;
            dop.op0 = static_cast<uint8_t>(z);
            dop.base_t = 7;
        } else if (x == 0 && z == 6 && y != 6) {
            if (!fits_page(2)) { if (ops_count > 0) break; stop = true; }
            else {
                dop.kind = IrKind::LdR_N;
                dop.len = 2;
                dop.op0 = static_cast<uint8_t>(y);
                dop.op1 = mem_read8(s, static_cast<uint16_t>(cur + 1));
                dop.base_t = 7;
            }
        } else if (op == 0x0Au || op == 0x1Au) {
            dop.kind = IrKind::LdA_Indirect;
            dop.op0 = (op == 0x0Au) ? 0u : 1u;
            dop.base_t = 7;
        } else if (op == 0x3Au) {
            if (!fits_page(3)) { if (ops_count > 0) break; stop = true; }
            else {
                dop.kind = IrKind::LdA_Indirect;
                dop.len = 3;
                dop.op0 = 2u;
                dop.imm16 = mem_read16(s, static_cast<uint16_t>(cur + 1));
                dop.base_t = 13;
            }
        } else if (op == 0x02u || op == 0x12u) {
            dop.kind = IrKind::LdIndirect_A;
            dop.op0 = (op == 0x02u) ? 0u : 1u;
            dop.base_t = 7;
        } else if (op == 0x32u) {
            if (!fits_page(3)) { if (ops_count > 0) break; stop = true; }
            else {
                dop.kind = IrKind::LdIndirect_A;
                dop.len = 3;
                dop.op0 = 2u;
                dop.imm16 = mem_read16(s, static_cast<uint16_t>(cur + 1));
                dop.base_t = 13;
            }
        } else if (x == 0 && z == 1 && (y & 1) == 0) {
            if (!fits_page(3)) { if (ops_count > 0) break; stop = true; }
            else {
                dop.kind = IrKind::LdRR_NN;
                dop.len = 3;
                dop.op0 = static_cast<uint8_t>(y >> 1);
                dop.imm16 = mem_read16(s, static_cast<uint16_t>(cur + 1));
                dop.base_t = 10;
            }
        } else if (x == 0 && z == 1 && (y & 1) == 1) {
            dop.kind = IrKind::AddHlRr;
            dop.op0 = static_cast<uint8_t>(y >> 1);
            dop.base_t = 11;
        } else if (x == 0 && z == 3) {
            dop.kind = (y & 1) ? IrKind::DecRR : IrKind::IncRR;
            dop.op0 = static_cast<uint8_t>(y >> 1);
            dop.base_t = 6;
        } else if (x == 0 && z == 4 && y != 6) {
            dop.kind = IrKind::IncR;
            dop.op0 = static_cast<uint8_t>(y);
            dop.base_t = 4;
        } else if (x == 0 && z == 5 && y != 6) {
            dop.kind = IrKind::DecR;
            dop.op0 = static_cast<uint8_t>(y);
            dop.base_t = 4;
        } else if (x == 2 && z != 6) {
            dop.kind = IrKind::AluA_R;
            dop.op0 = static_cast<uint8_t>(y);
            dop.op1 = static_cast<uint8_t>(z);
            dop.base_t = 4;
        } else if (x == 3 && z == 6) {
            if (!fits_page(2)) { if (ops_count > 0) break; stop = true; }
            else {
                dop.kind = IrKind::AluA_N;
                dop.len = 2;
                dop.op0 = static_cast<uint8_t>(y);
                dop.op1 = mem_read8(s, static_cast<uint16_t>(cur + 1));
                dop.base_t = 7;
            }
        } else if (x == 3 && z == 5 && (y & 1) == 0) {
            dop.kind = IrKind::PushRr;
            dop.op0 = static_cast<uint8_t>(y >> 1);
            dop.base_t = 11;
        } else if (x == 3 && z == 1 && (y & 1) == 0) {
            dop.kind = IrKind::PopRr;
            dop.op0 = static_cast<uint8_t>(y >> 1);
            dop.base_t = 10;
        } else if (op == 0xC3u) { // JP nn
            if (!fits_page(3)) { if (ops_count > 0) break; stop = true; }
            else {
                dop.kind = IrKind::JpNN;
                dop.len = 3;
                dop.imm16 = mem_read16(s, static_cast<uint16_t>(cur + 1));
                dop.base_t = 10;
                stop = true;
            }
        } else if (x == 3 && z == 2) { // JP cc, nn
            if (!fits_page(3)) { if (ops_count > 0) break; stop = true; }
            else {
                dop.kind = IrKind::JpCcNn;
                dop.len = 3;
                dop.op0 = static_cast<uint8_t>(y);
                dop.imm16 = mem_read16(s, static_cast<uint16_t>(cur + 1));
                dop.base_t = 10;
                stop = true;
            }
        } else if (op == 0x18u) { // JR e
            if (!fits_page(2)) { if (ops_count > 0) break; stop = true; }
            else {
                dop.kind = IrKind::JrE;
                dop.len = 2;
                int8_t e = static_cast<int8_t>(mem_read8(s, static_cast<uint16_t>(cur + 1)));
                dop.imm16 = static_cast<uint16_t>(cur + 2 + e);
                dop.base_t = 12;
                stop = true;
            }
        } else if (x == 0 && z == 0 && y >= 4) { // JR cc, e
            if (!fits_page(2)) { if (ops_count > 0) break; stop = true; }
            else {
                dop.kind = IrKind::JrCcE;
                dop.len = 2;
                dop.op0 = static_cast<uint8_t>(y - 4);
                int8_t e = static_cast<int8_t>(mem_read8(s, static_cast<uint16_t>(cur + 1)));
                dop.imm16 = static_cast<uint16_t>(cur + 2 + e);
                dop.base_t = 7;
                stop = true;
            }
        } else if (op == 0x10u && mode_ >= STORM_JIT_THREADED_SUPER) { // DJNZ
            if (!fits_page(2)) { if (ops_count > 0) break; stop = true; }
            else {
                int8_t e = static_cast<int8_t>(mem_read8(s, static_cast<uint16_t>(cur + 1)));
                uint16_t target = static_cast<uint16_t>(cur + 2 + e);
                if (target == cur && ops_count > 0) {
                    // Split before self-loop DJNZ $ so both preceding block and DJNZ burst native-JIT cleanly
                    break;
                }
                dop.kind = IrKind::DjnzE;
                dop.len = 2;
                dop.imm16 = target;
                dop.base_t = 13;
                stop = true;
            }
        } else if (op == 0xCDu) { // CALL nn
            if (!fits_page(3)) { if (ops_count > 0) break; stop = true; }
            else {
                dop.kind = IrKind::CallNn;
                dop.len = 3;
                dop.imm16 = mem_read16(s, static_cast<uint16_t>(cur + 1));
                dop.base_t = 17;
                stop = true;
            }
        } else if (op == 0xC9u) { // RET
            dop.kind = IrKind::Ret;
            dop.base_t = 10;
            stop = true;
        } else if (x == 3 && z == 0) { // RET cc
            dop.kind = IrKind::RetCc;
            dop.op0 = static_cast<uint8_t>(y);
            dop.base_t = 5;
            stop = true;
        } else if (op == 0xCBu) {
            if (!fits_page(2)) { if (ops_count > 0) break; stop = true; }
            else {
                uint8_t cb_op = mem_read8(s, static_cast<uint16_t>(cur + 1));
                int cx = cb_op >> 6;
                if (cx >= 1) {
                    dop.kind = IrKind::BitSetRes;
                    dop.len = 2;
                    dop.op0 = cb_op;
                    dop.base_t = ((cb_op & 7u) == 6u) ? (cx == 1 ? 12u : 15u) : 8u;
                } else {
                    dop.kind = IrKind::Standard;
                    stop = true;
                }
            }
        } else if (op == 0xEDu) {
            if (!fits_page(2)) { if (ops_count > 0) break; stop = true; }
            else {
                uint8_t op2 = mem_read8(s, static_cast<uint16_t>(cur + 1));
                if (op2 == 0xB0u && mode_ >= STORM_JIT_THREADED_SUPER) {
                    dop.kind = IrKind::LdirBurst;
                    dop.len = 2;
                    dop.base_t = 21;
                    stop = true;
                } else if (op2 == 0xB8u && mode_ >= STORM_JIT_THREADED_SUPER) {
                    dop.kind = IrKind::LddrBurst;
                    dop.len = 2;
                    dop.base_t = 21;
                    stop = true;
                } else if (op2 == 0x30u && s.IsZ80N) {
                    dop.kind = IrKind::Z80nMulDE;
                    dop.len = 2;
                    dop.base_t = 8;
                } else if (op2 == 0x31u && s.IsZ80N) {
                    dop.kind = IrKind::Z80nAddHlA;
                    dop.len = 2;
                    dop.base_t = 8;
                } else {
                    dop.kind = IrKind::Standard;
                    stop = true;
                }
            }
        } else {
            dop.kind = IrKind::Standard;
            stop = true;
        }

        op_arena_.push_back(dop);
        ++ops_count;
        tstates_hint += dop.base_t;
        if (stop) break;
        cur = static_cast<uint16_t>(cur + dop.len);
    }

    if (ops_count == 0) {
        DecodedOp fallback{};
        fallback.pc = pc;
        fallback.kind = IrKind::Standard;
        op_arena_.push_back(fallback);
        ops_count = 1;
        tstates_hint = 4;
    }

    blk.start_pc = pc;
    blk.bank_tag = slot_tag;
    blk.is_rom = is_rom_cached(s, pc) ? 1 : 0;
    blk.ops_offset = ops_start;
    blk.ops_count = ops_count;
    blk.tstates_hint = tstates_hint;
    blk.native_fn = nullptr;
    const DecodedOp& last_op = op_arena_[ops_start + ops_count - 1u];
    blk.end_pc = static_cast<uint16_t>(last_op.pc + last_op.len);

    // Backward flag-liveness pass: mark skip_flags = 1 when F is dead until unconditionally overwritten
    if (mode_ >= STORM_JIT_THREADED_SUPER && ops_count > 1) {
        bool flags_live = true; // conservative at block exit
        for (uint16_t idx = ops_count; idx-- > 0;) {
            DecodedOp& op = op_arena_[ops_start + idx];
            bool reads_flags = false;
            bool writes_all_flags = false;
            bool writes_partial_flags = false;

            switch (op.kind) {
                case IrKind::Standard:
                case IrKind::ExAfAf:
                case IrKind::JpCcNn:
                case IrKind::JrCcE:
                case IrKind::RetCc:
                    reads_flags = true;
                    break;
                case IrKind::PushRr:
                    reads_flags = (op.op0 == 3); // PUSH AF
                    break;
                case IrKind::PopRr:
                    writes_all_flags = (op.op0 == 3); // POP AF
                    break;
                case IrKind::AluA_R:
                case IrKind::AluA_N:
                    reads_flags = (op.op0 == 1 || op.op0 == 3); // ADC / SBC read C
                    writes_all_flags = true;
                    break;
                case IrKind::IncR:
                case IrKind::DecR:
                case IrKind::AddHlRr:
                    reads_flags = true; // preserve C or S/Z/PV
                    writes_partial_flags = true;
                    break;
                case IrKind::BitSetRes:
                    if ((op.op0 >> 6) == 1) { // BIT preserves C
                        reads_flags = true;
                        writes_partial_flags = true;
                    }
                    break;
                default:
                    break;
            }

            if (writes_all_flags && !reads_flags && !flags_live) {
                if (op.kind != IrKind::PopRr) { // POP AF must always load F from stack
                    op.skip_flags = 1;
                }
            } else if (writes_partial_flags && !flags_live) {
                // Every bit of F is overwritten before any read: safe to skip flag computation
                op.skip_flags = 1;
            }

            if (writes_all_flags && !reads_flags) {
                flags_live = false;
            } else if (reads_flags && !writes_partial_flags) {
                flags_live = true;
            } else if (writes_partial_flags && flags_live) {
                // Preserved bits (e.g. C or S/Z/PV) stay live
                flags_live = true;
            }
        }
    }

    // Attempt native x64 / ARM64 JIT compilation in STORM-Compiler mode
    if (mode_ == STORM_JIT_STORM_COMPILER && jit_.is_executable_ready()) {
        blk.native_fn = jit_.compile_block(&op_arena_[ops_start], ops_count, s);
        if (blk.native_fn) {
            ++native_jit_blocks_;
        }
    }

    blk.valid = 1;
    l1_table_[pc] = &blk;
    l1_bank_gen_[pc] = slot_tag;
    ++compiled_blocks_;
    return &blk;
}

uint32_t StormZ80Compiler::execute_ir_block(Z80CpuState& s, const CompiledBlock& blk) {
    if (blk.native_fn) {
        instructions_retired_ += blk.ops_count;
        return blk.native_fn(&s);
    }

    const DecodedOp* ops = &op_arena_[blk.ops_offset];
    const uint16_t count = blk.ops_count;
    uint32_t t = 0;
    for (uint16_t i = 0; i < count; ++i) {
        const DecodedOp& op = ops[i];
        ++instructions_retired_;
        switch (op.kind) {
            case IrKind::Nop:
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 4;
                break;
            case IrKind::LdR_R:
                *ptr_reg8(s, op.op0) = *ptr_reg8(s, op.op1);
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 4;
                break;
            case IrKind::LdR_N:
                *ptr_reg8(s, op.op0) = op.op1;
                s.PC = static_cast<uint16_t>(op.pc + 2);
                inc_r(s, 1u);
                t += 7;
                break;
            case IrKind::LdRR_NN:
                write_rr(s, op.op0, op.imm16, &s.HL);
                s.PC = static_cast<uint16_t>(op.pc + 3);
                inc_r(s, 1u);
                t += 10;
                break;
            case IrKind::IncRR:
                write_rr(s, op.op0, static_cast<uint16_t>(read_rr(s, op.op0, s.HL) + 1), &s.HL);
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 6;
                break;
            case IrKind::DecRR:
                write_rr(s, op.op0, static_cast<uint16_t>(read_rr(s, op.op0, s.HL) - 1), &s.HL);
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 6;
                break;
            case IrKind::IncR: {
                uint8_t* p = ptr_reg8(s, op.op0);
                *p = op.skip_flags ? static_cast<uint8_t>(*p + 1) : inc8(s, *p);
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 4;
                break;
            }
            case IrKind::DecR: {
                uint8_t* p = ptr_reg8(s, op.op0);
                *p = op.skip_flags ? static_cast<uint8_t>(*p - 1) : dec8(s, *p);
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 4;
                break;
            }
            case IrKind::AluA_R:
                if (!op.skip_flags) {
                    alu_a(s, op.op0, *ptr_reg8(s, op.op1));
                } else {
                    uint8_t v = *ptr_reg8(s, op.op1);
                    switch (op.op0 & 7) {
                        case 0: s.A = static_cast<uint8_t>(s.A + v); break;
                        case 2: s.A = static_cast<uint8_t>(s.A - v); break;
                        case 4: s.A &= v; break;
                        case 5: s.A ^= v; break;
                        case 6: s.A |= v; break;
                        case 7: break;
                        default: alu_a(s, op.op0, v); break;
                    }
                }
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 4;
                break;
            case IrKind::AluA_N:
                if (!op.skip_flags) {
                    alu_a(s, op.op0, op.op1);
                } else {
                    switch (op.op0 & 7) {
                        case 0: s.A = static_cast<uint8_t>(s.A + op.op1); break;
                        case 2: s.A = static_cast<uint8_t>(s.A - op.op1); break;
                        case 4: s.A &= op.op1; break;
                        case 5: s.A ^= op.op1; break;
                        case 6: s.A |= op.op1; break;
                        case 7: break;
                        default: alu_a(s, op.op0, op.op1); break;
                    }
                }
                s.PC = static_cast<uint16_t>(op.pc + 2);
                inc_r(s, 1u);
                t += 7;
                break;
            case IrKind::ExDeHl:
                std::swap(s.DE, s.HL);
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 4;
                break;
            case IrKind::ExAfAf:
                std::swap(s.AF, s.AF_);
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 4;
                break;
            case IrKind::Exx:
                std::swap(s.BC, s.BC_);
                std::swap(s.DE, s.DE_);
                std::swap(s.HL, s.HL_);
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 4;
                break;
            case IrKind::AddHlRr: {
                uint16_t rhs = read_rr(s, op.op0, s.HL);
                if (op.skip_flags) {
                    s.MemPtr = static_cast<uint16_t>(s.HL + 1);
                    s.HL = static_cast<uint16_t>(s.HL + rhs);
                } else {
                    s.HL = add16(s, s.HL, rhs);
                }
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 11;
                break;
            }
            case IrKind::LdR_HL:
                *ptr_reg8(s, op.op0) = mem_read8(s, s.HL);
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 7;
                break;
            case IrKind::LdHL_R:
                mem_write8(s, s.HL, *ptr_reg8(s, op.op0));
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 7;
                if (!blk.valid) return t;
                break;
            case IrKind::LdA_Indirect: {
                uint16_t addr = (op.op0 == 0) ? s.BC : (op.op0 == 1) ? s.DE : op.imm16;
                s.A = mem_read8(s, addr);
                s.MemPtr = static_cast<uint16_t>(addr + 1);
                s.PC = static_cast<uint16_t>(op.pc + op.len);
                inc_r(s, 1u);
                t += op.base_t;
                break;
            }
            case IrKind::LdIndirect_A: {
                uint16_t addr = (op.op0 == 0) ? s.BC : (op.op0 == 1) ? s.DE : op.imm16;
                mem_write8(s, addr, s.A);
                s.MemPtr = static_cast<uint16_t>((static_cast<uint16_t>(s.A) << 8) | ((addr + 1) & 0xFFu));
                s.PC = static_cast<uint16_t>(op.pc + op.len);
                inc_r(s, 1u);
                t += op.base_t;
                if (!blk.valid) return t;
                break;
            }
            case IrKind::PushRr:
                push16(s, read_rr_push(s, op.op0, s.HL));
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 11;
                if (!blk.valid) return t;
                break;
            case IrKind::PopRr:
                write_rr_pop(s, op.op0, pop16(s), &s.HL);
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 10;
                break;
            case IrKind::CallNn: {
                uint16_t ret_pc = static_cast<uint16_t>(op.pc + 3);
                s.MemPtr = op.imm16;
                push16(s, ret_pc);
                s.PC = op.imm16;
                inc_r(s, 1u);
                t += 17;
                return t;
            }
            case IrKind::JpNN:
            case IrKind::JrE:
                s.PC = op.imm16;
                s.MemPtr = op.imm16;
                inc_r(s, 1u);
                t += op.base_t;
                return t;
            case IrKind::JpCcNn:
                s.MemPtr = op.imm16;
                s.PC = eval_cc(s.F, op.op0) ? op.imm16 : static_cast<uint16_t>(op.pc + 3);
                inc_r(s, 1u);
                t += 10;
                return t;
            case IrKind::JrCcE:
                if (eval_cc(s.F, op.op0)) {
                    s.PC = op.imm16;
                    s.MemPtr = op.imm16;
                    inc_r(s, 1u);
                    t += 12;
                } else {
                    s.PC = static_cast<uint16_t>(op.pc + 2);
                    inc_r(s, 1u);
                    t += 7;
                }
                return t;
            case IrKind::DjnzE: {
                uint32_t iters = 0;
                while (s.B > 1 && op.imm16 == op.pc && iters < 64) {
                    --s.B;
                    t += 13;
                    ++iters;
                }
                --s.B;
                if (s.B != 0) {
                    s.PC = op.imm16;
                    s.MemPtr = op.imm16;
                    t += 13;
                } else {
                    s.PC = static_cast<uint16_t>(op.pc + 2);
                    t += 8;
                }
                inc_r(s, iters + 1u);
                instructions_retired_ += iters;
                return t;
            }
            case IrKind::Ret:
                s.PC = pop16(s);
                s.MemPtr = s.PC;
                inc_r(s, 1u);
                t += 10;
                return t;
            case IrKind::RetCc:
                if (eval_cc(s.F, op.op0)) {
                    s.PC = pop16(s);
                    s.MemPtr = s.PC;
                    inc_r(s, 1u);
                    t += 11;
                } else {
                    s.PC = static_cast<uint16_t>(op.pc + 1);
                    inc_r(s, 1u);
                    t += 5;
                }
                return t;
            case IrKind::BitSetRes: {
                uint8_t cb_op = op.op0;
                int cx = cb_op >> 6;
                int cy = (cb_op >> 3) & 7;
                int cz = cb_op & 7;
                uint8_t val = (cz == 6) ? mem_read8(s, s.HL) : *ptr_reg8(s, cz);
                if (cx == 1) { // BIT
                    if (!op.skip_flags) {
                        uint8_t masked = val & static_cast<uint8_t>(1u << cy);
                        uint8_t f = (s.F & FLAG_C) | FLAG_H;
                        if (masked == 0) f |= (FLAG_Z | FLAG_PV);
                        if (cy == 7 && (val & 0x80u)) f |= FLAG_S;
                        if (cz == 6) {
                            f |= static_cast<uint8_t>((s.MemPtr >> 8) & (FLAG_5 | FLAG_3));
                        } else {
                            f |= (val & (FLAG_5 | FLAG_3));
                        }
                        s.F = f;
                    }
                    s.PC = static_cast<uint16_t>(op.pc + 2);
                    inc_r(s, 1u);
                    t += (cz == 6) ? 12u : 8u;
                } else {
                    uint8_t res = (cx == 2) ? static_cast<uint8_t>(val & ~(1u << cy))
                                            : static_cast<uint8_t>(val | (1u << cy));
                    if (cz == 6) {
                        mem_write8(s, s.HL, res);
                    } else {
                        *ptr_reg8(s, cz) = res;
                    }
                    s.PC = static_cast<uint16_t>(op.pc + 2);
                    inc_r(s, 1u);
                    t += (cz == 6) ? 15u : 8u;
                    if (cz == 6 && !blk.valid) return t;
                }
                break;
            }
            case IrKind::LdirBurst: {
                uint32_t max_burst = std::min<uint32_t>(s.BC ? s.BC : 65536u, 256u);
                uint8_t last_v = 0;
                uint32_t iters = 0;
                for (uint32_t k = 0; k < max_burst; ++k) {
                    last_v = mem_read8(s, s.HL++);
                    mem_write8(s, s.DE++, last_v);
                    --s.BC;
                    ++iters;
                    t += (s.BC != 0) ? 21u : 16u;
                    if (s.BC == 0 || !blk.valid) break;
                }
                uint8_t n = static_cast<uint8_t>(s.A + last_v);
                s.F = (s.F & (FLAG_S | FLAG_Z | FLAG_C)) | (n & FLAG_3) | ((n & 0x02u) ? FLAG_5 : 0) | (s.BC ? FLAG_PV : 0);
                s.PC = (s.BC == 0) ? static_cast<uint16_t>(op.pc + 2) : op.pc;
                inc_r(s, iters * 2u);
                if (iters > 1u) instructions_retired_ += (iters - 1u);
                return t;
            }
            case IrKind::LddrBurst: {
                uint32_t max_burst = std::min<uint32_t>(s.BC ? s.BC : 65536u, 256u);
                uint8_t last_v = 0;
                uint32_t iters = 0;
                for (uint32_t k = 0; k < max_burst; ++k) {
                    last_v = mem_read8(s, s.HL--);
                    mem_write8(s, s.DE--, last_v);
                    --s.BC;
                    ++iters;
                    t += (s.BC != 0) ? 21u : 16u;
                    if (s.BC == 0 || !blk.valid) break;
                }
                uint8_t n = static_cast<uint8_t>(s.A + last_v);
                s.F = (s.F & (FLAG_S | FLAG_Z | FLAG_C)) | (n & FLAG_3) | ((n & 0x02u) ? FLAG_5 : 0) | (s.BC ? FLAG_PV : 0);
                s.PC = (s.BC == 0) ? static_cast<uint16_t>(op.pc + 2) : op.pc;
                inc_r(s, iters * 2u);
                if (iters > 1u) instructions_retired_ += (iters - 1u);
                return t;
            }
            case IrKind::Z80nMulDE:
                s.DE = static_cast<uint16_t>(static_cast<uint16_t>(s.D) * static_cast<uint16_t>(s.E));
                s.PC = static_cast<uint16_t>(op.pc + 2);
                inc_r(s, 2u);
                t += 8;
                break;
            case IrKind::Z80nAddHlA:
                s.HL = static_cast<uint16_t>(s.HL + s.A);
                s.PC = static_cast<uint16_t>(op.pc + 2);
                inc_r(s, 2u);
                t += 8;
                break;
            case IrKind::Halt:
                s.Halted = 1;
                s.PC = static_cast<uint16_t>(op.pc + 1);
                inc_r(s, 1u);
                t += 4;
                return t;
            default:
                s.PC = op.pc;
                t += exec_single_internal(s);
                return t;
        }
    }
    return t;
}

uint32_t StormZ80Compiler::step_single(Z80CpuState& s) {
    ++instructions_retired_;
    uint32_t t = exec_single_internal(s);
    s.TStates += t;
    return t;
}

uint32_t StormZ80Compiler::run_cycles(Z80CpuState& s, uint32_t budget_tstates) {
    uint32_t elapsed = 0;
    if (mode_ == STORM_JIT_INTERPRETER) {
        while (elapsed < budget_tstates) {
            uint32_t t = exec_single_internal(s);
            s.TStates += t;
            elapsed += t;
        }
        instructions_retired_ += (elapsed / 6u) + 1u;
        return elapsed;
    }

    while (elapsed < budget_tstates) {
        if (s.Halted) {
            uint32_t rem = budget_tstates - elapsed;
            uint32_t step = (rem + 3u) & ~3u;
            if (step == 0) step = 4;
            s.TStates += step;
            elapsed += step;
            break;
        }
        const CompiledBlock* blk = get_or_compile_block(s, s.PC);
        uint32_t t = execute_ir_block(s, *blk);
        if (!blk->native_fn) {
            s.TStates += t;
        }
        elapsed += t;
    }
    return elapsed;
}

uint32_t StormZ80Compiler::trigger_irq(Z80CpuState& s, uint8_t vector) {
    if (!s.IFF1) return 0;
    s.Halted = 0;
    s.IFF1 = s.IFF2 = 0;
    push16(s, s.PC);
    if (s.IM == 2) {
        uint16_t vec_addr = static_cast<uint16_t>((static_cast<uint16_t>(s.I) << 8) | vector);
        s.PC = mem_read16(s, vec_addr);
        s.TStates += 19;
        return 19;
    } else if (s.IM == 0) {
        s.PC = 0x0038u;
        s.TStates += 13;
        return 13;
    }
    s.PC = 0x0038u;
    s.TStates += 13;
    return 13;
}

uint32_t StormZ80Compiler::trigger_nmi(Z80CpuState& s) {
    s.Halted = 0;
    s.IFF2 = s.IFF1;
    s.IFF1 = 0;
    push16(s, s.PC);
    s.PC = 0x0066u;
    s.TStates += 11;
    return 11;
}

void StormZ80Compiler::get_stats(StormCompilerStats& out, float clock_mhz) const {
    out.mode = mode_;
    out.native_jit_active = (mode_ == STORM_JIT_STORM_COMPILER && jit_.is_executable_ready()) ? 1 : 0;
    out.compiled_blocks = compiled_blocks_;
    out.native_jit_blocks = native_jit_blocks_;
    out.cache_hits = cache_hits_;
    out.cache_misses = cache_misses_;
    out.smc_invalidations = smc_invalidations_;
    out.ro_rom_hits = ro_rom_hits_;
    out.instructions_retired = instructions_retired_;
    out.code_cache_used_bytes = jit_.used_bytes();
    out.code_cache_capacity_bytes = jit_.capacity_bytes();
    out.estimated_mhz = clock_mhz;
    (void)&cpu_supports_avx2;
    (void)&simd_diff_64_bytes;
    (void)&simd_swizzle_rgba_bgra_16;
    out.jit_supported_by_engine = 1;
}

} // namespace storm::compiler
