#include "storm_compiler.hpp"
#include <cstring>

#if defined(__aarch64__) && !defined(_WIN32)
#include <sys/mman.h>
#include <sys/syscall.h>
#include <unistd.h>
#ifndef MFD_CLOEXEC
#define MFD_CLOEXEC 0x0001U
#endif
#define STORM_HAS_A64_JIT 1
#endif

namespace storm::compiler {

#if defined(STORM_HAS_A64_JIT)

static inline void flush_dual_va_cache(uint8_t* rw, uint8_t* rx, size_t len) {
    if (len == 0) return;
#if defined(__aarch64__)
    if (!rw || rw == rx) {
        uint8_t* target = rx ? rx : rw;
        if (target) {
            __builtin___clear_cache(reinterpret_cast<char*>(target), reinterpret_cast<char*>(target + len));
        }
        return;
    }
    uint64_t ctr = 0;
    asm volatile("mrs %0, ctr_el0" : "=r"(ctr));
    const size_t dline = static_cast<size_t>(4u) << (ctr & 0xFu);
    const size_t iline = static_cast<size_t>(4u) << ((ctr >> 16) & 0xFu);
    uintptr_t rw_start = reinterpret_cast<uintptr_t>(rw) & ~(dline - 1u);
    uintptr_t rw_end = reinterpret_cast<uintptr_t>(rw) + len;
    for (uintptr_t addr = rw_start; addr < rw_end; addr += dline) {
        asm volatile("dc cvau, %0" :: "r"(addr) : "memory");
    }
    asm volatile("dsb ish" ::: "memory");
    uintptr_t rx_start = reinterpret_cast<uintptr_t>(rx) & ~(iline - 1u);
    uintptr_t rx_end = reinterpret_cast<uintptr_t>(rx) + len;
    for (uintptr_t addr = rx_start; addr < rx_end; addr += iline) {
        asm volatile("ic ivau, %0" :: "r"(addr) : "memory");
    }
    asm volatile("dsb ish\nisb" ::: "memory");
#else
    uint8_t* target = rx ? rx : rw;
    if (target) {
        __builtin___clear_cache(reinterpret_cast<char*>(target), reinterpret_cast<char*>(target + len));
    }
#endif
}

NativeJitEmitter::~NativeJitEmitter() {
    shutdown();
}

bool NativeJitEmitter::init(size_t capacity_bytes) {
    shutdown();
    long raw_ps = sysconf(_SC_PAGESIZE);
    size_t page_sz = (raw_ps > 0) ? static_cast<size_t>(raw_ps) : 4096u;
    if (page_sz < 4096u) page_sz = 4096u;
    if (capacity_bytes < page_sz) capacity_bytes = page_sz;
    capacity_bytes = (capacity_bytes + page_sz - 1u) & ~(page_sz - 1u);
#if defined(__NR_memfd_create)
    int fd = static_cast<int>(syscall(__NR_memfd_create, "storm_jit_a64", MFD_CLOEXEC));
    if (fd >= 0) {
        if (ftruncate(fd, static_cast<off_t>(capacity_bytes)) == 0) {
            void* rw = mmap(nullptr, capacity_bytes, PROT_READ | PROT_WRITE, MAP_SHARED, fd, 0);
            void* rx = mmap(nullptr, capacity_bytes, PROT_READ | PROT_EXEC, MAP_SHARED, fd, 0);
            if (rw != MAP_FAILED && rx != MAP_FAILED) {
                memfd_ = fd;
                buffer_ = static_cast<uint8_t*>(rw);
                rx_buffer_ = static_cast<uint8_t*>(rx);
                capacity_ = capacity_bytes;
                cursor_ = 0;
                ready_ = true;
                return true;
            }
            if (rw != MAP_FAILED) munmap(rw, capacity_bytes);
            if (rx != MAP_FAILED) munmap(rx, capacity_bytes);
        }
        close(fd);
    }
#endif
    void* mem = mmap(nullptr, capacity_bytes, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    if (mem == MAP_FAILED) {
        ready_ = false;
        return false;
    }
    if (mprotect(mem, capacity_bytes, PROT_READ | PROT_EXEC) != 0) {
        munmap(mem, capacity_bytes);
        ready_ = false;
        return false;
    }
    mprotect(mem, capacity_bytes, PROT_READ | PROT_WRITE);
    buffer_ = static_cast<uint8_t*>(mem);
    rx_buffer_ = nullptr;
    capacity_ = capacity_bytes;
    cursor_ = 0;
    ready_ = true;
    return true;
}

void NativeJitEmitter::shutdown() {
    if (rx_buffer_ && rx_buffer_ != buffer_) {
        munmap(rx_buffer_, capacity_);
    }
    rx_buffer_ = nullptr;
    if (buffer_) {
        munmap(buffer_, capacity_);
        buffer_ = nullptr;
    }
    if (memfd_ >= 0) {
        close(memfd_);
        memfd_ = -1;
    }
    capacity_ = 0;
    cursor_ = 0;
    ready_ = false;
}

void NativeJitEmitter::reset_cache() {
    if (buffer_ && !rx_buffer_) {
        mprotect(buffer_, capacity_, PROT_READ | PROT_WRITE);
    }
    cursor_ = 0;
}

namespace {

inline int a64_z80_reg8_offset(uint8_t r) {
    switch (r & 7u) {
        case 0: return static_cast<int>(offsetof(Z80CpuState, B));
        case 1: return static_cast<int>(offsetof(Z80CpuState, C));
        case 2: return static_cast<int>(offsetof(Z80CpuState, D));
        case 3: return static_cast<int>(offsetof(Z80CpuState, E));
        case 4: return static_cast<int>(offsetof(Z80CpuState, H));
        case 5: return static_cast<int>(offsetof(Z80CpuState, L));
        case 7: return static_cast<int>(offsetof(Z80CpuState, A));
        default: return -1;
    }
}

inline int a64_z80_reg16_offset(uint8_t rr) {
    switch (rr & 3u) {
        case 0: return static_cast<int>(offsetof(Z80CpuState, BC));
        case 1: return static_cast<int>(offsetof(Z80CpuState, DE));
        case 2: return static_cast<int>(offsetof(Z80CpuState, HL));
        case 3: return static_cast<int>(offsetof(Z80CpuState, SP));
        default: return -1;
    }
}

class A64Writer {
public:
    uint32_t* base;
    size_t    max_words;
    size_t    words = 0;
    bool      ok = true;

    void emit(uint32_t insn) {
        if (words >= max_words) { ok = false; return; }
        base[words++] = insn;
    }
    // MOVZ Wd, #imm16
    void movz_w(uint32_t wd, uint16_t imm) {
        emit(0x52800000u | (static_cast<uint32_t>(imm) << 5) | (wd & 31u));
    }
    // LDRB Wt, [X0, #imm12]
    void ldrb_x0(uint32_t wt, int off) {
        emit(0x39400000u | (static_cast<uint32_t>(off & 0xFFF) << 10) | (wt & 31u));
    }
    // STRB Wt, [X0, #imm12]
    void strb_x0(uint32_t wt, int off) {
        emit(0x39000000u | (static_cast<uint32_t>(off & 0xFFF) << 10) | (wt & 31u));
    }
    // LDRH Wt, [X0, #imm12_even]
    void ldrh_x0(uint32_t wt, int off) {
        emit(0x79400000u | ((static_cast<uint32_t>(off >> 1) & 0xFFF) << 10) | (wt & 31u));
    }
    // STRH Wt, [X0, #imm12_even]
    void strh_x0(uint32_t wt, int off) {
        emit(0x79000000u | ((static_cast<uint32_t>(off >> 1) & 0xFFF) << 10) | (wt & 31u));
    }
    // LDR Wt, [X0, #imm12_4]
    void ldrw_x0(uint32_t wt, int off) {
        emit(0xB9400000u | ((static_cast<uint32_t>(off >> 2) & 0xFFF) << 10) | (wt & 31u));
    }
    // STR Wt, [X0, #imm12_4]
    void strw_x0(uint32_t wt, int off) {
        emit(0xB9000000u | ((static_cast<uint32_t>(off >> 2) & 0xFFF) << 10) | (wt & 31u));
    }
    // ADD Wd, Wn, #imm12
    void add_w_imm(uint32_t wd, uint32_t wn, uint32_t imm12) {
        emit(0x11000000u | ((imm12 & 0xFFFu) << 10) | ((wn & 31u) << 5) | (wd & 31u));
    }
    // SUB Wd, Wn, #imm12
    void sub_w_imm(uint32_t wd, uint32_t wn, uint32_t imm12) {
        emit(0x51000000u | ((imm12 & 0xFFFu) << 10) | ((wn & 31u) << 5) | (wd & 31u));
    }
    // ADD Wd, Wn, Wm
    void add_w_reg(uint32_t wd, uint32_t wn, uint32_t wm) {
        emit(0x0B000000u | ((wm & 31u) << 16) | ((wn & 31u) << 5) | (wd & 31u));
    }
    // SUB Wd, Wn, Wm
    void sub_w_reg(uint32_t wd, uint32_t wn, uint32_t wm) {
        emit(0x4B000000u | ((wm & 31u) << 16) | ((wn & 31u) << 5) | (wd & 31u));
    }
    // AND / ORR / EOR Wd, Wn, Wm
    void and_w_reg(uint32_t wd, uint32_t wn, uint32_t wm) {
        emit(0x0A000000u | ((wm & 31u) << 16) | ((wn & 31u) << 5) | (wd & 31u));
    }
    void orr_w_reg(uint32_t wd, uint32_t wn, uint32_t wm) {
        emit(0x2A000000u | ((wm & 31u) << 16) | ((wn & 31u) << 5) | (wd & 31u));
    }
    void eor_w_reg(uint32_t wd, uint32_t wn, uint32_t wm) {
        emit(0x4A000000u | ((wm & 31u) << 16) | ((wn & 31u) << 5) | (wd & 31u));
    }
    // MUL Wd, Wn, Wm (MADD Wd, Wn, Wm, WZR)
    void mul_w(uint32_t wd, uint32_t wn, uint32_t wm) {
        emit(0x1B007C00u | ((wm & 31u) << 16) | ((wn & 31u) << 5) | (wd & 31u));
    }
    // BFM Wd, Wn, #immr, #imms (used for BFXIL Wd, Wn, #0, #width -> imms = width - 1)
    void bfxil_w_0_7(uint32_t wd, uint32_t wn) {
        emit(0x33001800u | ((wn & 31u) << 5) | (wd & 31u));
    }
    // UXTB Wd, Wn (UBFM Wd, Wn, #0, #7)
    void uxtb_w(uint32_t wd, uint32_t wn) {
        emit(0x53001C00u | ((wn & 31u) << 5) | (wd & 31u));
    }
    // CMP Wn, #imm12 (SUBS WZR, Wn, #imm12)
    void cmp_w_imm(uint32_t wn, uint32_t imm12) {
        emit(0x7100001Fu | ((imm12 & 0xFFFu) << 10) | ((wn & 31u) << 5));
    }
    // CSEL Wd, Wn, Wm, cond (0x1A800000)
    void csel_w(uint32_t wd, uint32_t wn, uint32_t wm, uint32_t cond) {
        emit(0x1A800000u | ((wm & 31u) << 16) | ((cond & 15u) << 12) | ((wn & 31u) << 5) | (wd & 31u));
    }
    // ADD Xd, Xn, #imm12 (64-bit)
    void add_x_imm(uint32_t xd, uint32_t xn, uint32_t imm12) {
        emit(0x91000000u | ((imm12 & 0xFFFu) << 10) | ((xn & 31u) << 5) | (xd & 31u));
    }
    // LDR Xt, [Xn, Xm, LSL #3]
    void ldr_x_reg_lsl3(uint32_t xt, uint32_t xn, uint32_t xm) {
        emit(0xF8607800u | ((xm & 31u) << 16) | ((xn & 31u) << 5) | (xt & 31u));
    }
    // LDRB Wt, [Xn, Xm]
    void ldrb_reg(uint32_t wt, uint32_t xn, uint32_t xm) {
        emit(0x38606800u | ((xm & 31u) << 16) | ((xn & 31u) << 5) | (wt & 31u));
    }
    // UBFX Wd, Wn, #12, #4 (addr >> 12)
    void ubfx_w_12_4(uint32_t wd, uint32_t wn) {
        emit(0x530C3C00u | ((wn & 31u) << 5) | (wd & 31u));
    }
    // UBFX Wd, Wn, #0, #12 (addr & 0xFFF)
    void ubfx_w_0_12(uint32_t wd, uint32_t wn) {
        emit(0x53002C00u | ((wn & 31u) << 5) | (wd & 31u));
    }
    // BIC Wd, Wn, Wm
    void bic_w_reg(uint32_t wd, uint32_t wn, uint32_t wm) {
        emit(0x0A200000u | ((wm & 31u) << 16) | ((wn & 31u) << 5) | (wd & 31u));
    }
    // CBZ Wt, #imm19 (word offset)
    void cbz_w(uint32_t wt, int32_t word_off) {
        emit(0x34000000u | ((static_cast<uint32_t>(word_off) & 0x7FFFFu) << 5) | (wt & 31u));
    }
    // CBNZ Wt, #imm19 (word offset)
    void cbnz_w(uint32_t wt, int32_t word_off) {
        emit(0x35000000u | ((static_cast<uint32_t>(word_off) & 0x7FFFFu) << 5) | (wt & 31u));
    }
    // B #imm26 (word offset)
    void b_imm(int32_t word_off) {
        emit(0x14000000u | (static_cast<uint32_t>(word_off) & 0x3FFFFFFu));
    }
    void ret() { emit(0xD65F03C0u); }
};

} // namespace

NativeJitFn NativeJitEmitter::compile_block(const DecodedOp* ops, size_t count, const Z80CpuState& state) {
    if (!ready_ || !ops || count == 0 || count > 64) return nullptr;
    if (cursor_ + 2048 >= capacity_) return nullptr;

    bool all_read_pages_valid = true;
    for (int s = 0; s < 16; ++s) {
        if (!state.ReadPages[s]) {
            all_read_pages_valid = false;
            break;
        }
    }

    // Special-case native DJNZ self-loop burst (10 FE)
    if (count == 1 && ops[0].kind == IrKind::DjnzE && ops[0].imm16 == ops[0].pc) {
        size_t aligned_cursor = (cursor_ + 15u) & ~size_t(15u);
        if (!rx_buffer_ && mprotect(buffer_, capacity_, PROT_READ | PROT_WRITE) != 0) return nullptr;
        A64Writer w{ reinterpret_cast<uint32_t*>(buffer_ + aligned_cursor), (capacity_ - aligned_cursor) / 4u };

        const int b_off = static_cast<int>(offsetof(Z80CpuState, B));
        const int r_off = static_cast<int>(offsetof(Z80CpuState, R));
        const int pc_off = static_cast<int>(offsetof(Z80CpuState, PC));
        const int mp_off = static_cast<int>(offsetof(Z80CpuState, MemPtr));
        const int ts_off = static_cast<int>(offsetof(Z80CpuState, TStates));

        // w9 = B; w10 = iters = (B > 1) ? min(B - 1, 64) : 0 (cond 8 = HI, > unsigned)
        w.ldrb_x0(9, b_off);
        w.movz_w(10, 0);
        w.sub_w_imm(11, 9, 1);
        w.cmp_w_imm(9, 1);
        w.csel_w(10, 11, 10, 8); // HI
        w.movz_w(11, 64);
        w.cmp_w_imm(10, 64);
        w.csel_w(10, 11, 10, 8); // HI -> clamp to 64

        // w11 = iters + 1; w9 = (B - w11) & 0xFF
        w.add_w_imm(11, 10, 1);
        w.sub_w_reg(9, 9, 11);
        w.uxtb_w(9, 9);
        w.strb_x0(9, b_off);

        // Update R preserving bit 7
        w.ldrb_x0(12, r_off);
        w.add_w_reg(13, 12, 11);
        w.bfxil_w_0_7(12, 13);
        w.strb_x0(12, r_off);

        // w10 = iters * 13
        w.movz_w(12, 13);
        w.mul_w(10, 10, 12);
        w.cbz_w(9, 6); // skip 5 taken instructions to else
        w.movz_w(12, ops[0].pc);
        w.strh_x0(12, pc_off);
        w.strh_x0(12, mp_off);
        w.add_w_imm(10, 10, 13);
        w.b_imm(4);    // skip 3 not-taken instructions
        w.movz_w(12, static_cast<uint16_t>(ops[0].pc + 2));
        w.strh_x0(12, pc_off);
        w.add_w_imm(10, 10, 8);

        w.ldrw_x0(12, ts_off);
        w.add_w_reg(12, 12, 10);
        w.strw_x0(12, ts_off);
        w.add_w_imm(0, 10, 0);
        w.ret();

        if (!w.ok) {
            if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC);
            return nullptr;
        }
        size_t code_bytes = w.words * 4u;
        uint8_t* exec_base = rx_buffer_ ? rx_buffer_ : buffer_;
        flush_dual_va_cache(buffer_ + aligned_cursor, exec_base + aligned_cursor, code_bytes);
        if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC);
        NativeJitFn fn = reinterpret_cast<NativeJitFn>(exec_base + aligned_cursor);
        cursor_ = aligned_cursor + code_bytes;
        return fn;
    }

    uint32_t total_t = 0;
    uint32_t r_inc = 0;
    uint16_t next_pc = ops[0].pc;
    bool set_memptr = false;
    uint16_t final_memptr = 0;
    bool has_cond_branch = false;
    bool has_djnz_branch = false;
    for (size_t i = 0; i < count; ++i) {
        const auto& op = ops[i];
        switch (op.kind) {
            case IrKind::Nop:
            case IrKind::LdR_R:
            case IrKind::LdR_N:
            case IrKind::LdRR_NN:
            case IrKind::IncRR:
            case IrKind::DecRR:
            case IrKind::ExDeHl:
            case IrKind::ExAfAf:
            case IrKind::Exx:
                r_inc += 1u;
                break;
            case IrKind::LdR_HL:
            case IrKind::LdA_Indirect:
                if (!all_read_pages_valid) return nullptr;
                r_inc += 1u;
                break;
            case IrKind::BitSetRes: {
                int cx = op.op0 >> 6;
                int cz = op.op0 & 7;
                if (cx < 2 || cz == 6) return nullptr; // RES/SET on register only
                r_inc += 1u;
                break;
            }
            case IrKind::Z80nMulDE:
            case IrKind::Z80nAddHlA:
                r_inc += 2u;
                break;
            case IrKind::AddHlRr:
            case IrKind::IncR:
            case IrKind::DecR:
                if (!op.skip_flags) return nullptr;
                r_inc += 1u;
                break;
            case IrKind::AluA_R:
                if (op.op0 == 5 && op.op1 == 7) { // XOR A is always A=0, F=0x44 (Z|PV)
                    r_inc += 1u;
                    break;
                }
                if (!op.skip_flags) return nullptr;
                if (op.op0 != 0 && op.op0 != 2 && op.op0 != 4 && op.op0 != 5 && op.op0 != 6 && op.op0 != 7) return nullptr;
                r_inc += 1u;
                break;
            case IrKind::AluA_N:
                if (!op.skip_flags) return nullptr;
                if (op.op0 != 0 && op.op0 != 2 && op.op0 != 4 && op.op0 != 5 && op.op0 != 6 && op.op0 != 7) return nullptr;
                r_inc += 1u;
                break;
            case IrKind::JpNN:
            case IrKind::JrE:
                if (i + 1 != count) return nullptr;
                set_memptr = true;
                final_memptr = op.imm16;
                r_inc += 1u;
                break;
            case IrKind::JpCcNn:
                if (i + 1 != count || op.op0 > 7u) return nullptr;
                has_cond_branch = true;
                set_memptr = true;
                final_memptr = op.imm16;
                r_inc += 1u;
                break;
            case IrKind::JrCcE:
                if (i + 1 != count || op.op0 > 3u) return nullptr;
                has_cond_branch = true;
                r_inc += 1u;
                break;
            case IrKind::DjnzE:
                if (i + 1 != count) return nullptr;
                has_djnz_branch = true;
                r_inc += 1u;
                break;
            default:
                return nullptr;
        }
        total_t += op.base_t;
        next_pc = static_cast<uint16_t>(op.pc + op.len);
    }
    if (total_t + (has_cond_branch ? 5u : 0u) > 4095u) return nullptr;

    size_t aligned_cursor = (cursor_ + 15u) & ~size_t(15u);
    if (!rx_buffer_ && mprotect(buffer_, capacity_, PROT_READ | PROT_WRITE) != 0) return nullptr;

    A64Writer w{ reinterpret_cast<uint32_t*>(buffer_ + aligned_cursor), (capacity_ - aligned_cursor) / 4u };
    uint16_t final_pc = next_pc;

    for (size_t i = 0; i < count; ++i) {
        const auto& op = ops[i];
        switch (op.kind) {
            case IrKind::Nop:
                break;
            case IrKind::LdR_R: {
                int dst = a64_z80_reg8_offset(op.op0);
                int src = a64_z80_reg8_offset(op.op1);
                if (dst < 0 || src < 0) { if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                if (dst != src) {
                    w.ldrb_x0(9, src);
                    w.strb_x0(9, dst);
                }
                break;
            }
            case IrKind::LdR_N: {
                int dst = a64_z80_reg8_offset(op.op0);
                if (dst < 0) { if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                w.movz_w(9, op.op1);
                w.strb_x0(9, dst);
                break;
            }
            case IrKind::LdRR_NN: {
                int dst = a64_z80_reg16_offset(op.op0);
                if (dst < 0) { if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                w.movz_w(9, op.imm16);
                w.strh_x0(9, dst);
                break;
            }
            case IrKind::IncRR: {
                int dst = a64_z80_reg16_offset(op.op0);
                if (dst < 0) { if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                w.ldrh_x0(9, dst);
                w.add_w_imm(9, 9, 1);
                w.strh_x0(9, dst);
                break;
            }
            case IrKind::DecRR: {
                int dst = a64_z80_reg16_offset(op.op0);
                if (dst < 0) { if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                w.ldrh_x0(9, dst);
                w.sub_w_imm(9, 9, 1);
                w.strh_x0(9, dst);
                break;
            }
            case IrKind::IncR: {
                int dst = a64_z80_reg8_offset(op.op0);
                if (dst < 0) { if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                w.ldrb_x0(9, dst);
                w.add_w_imm(9, 9, 1);
                w.strb_x0(9, dst);
                break;
            }
            case IrKind::DecR: {
                int dst = a64_z80_reg8_offset(op.op0);
                if (dst < 0) { if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                w.ldrb_x0(9, dst);
                w.sub_w_imm(9, 9, 1);
                w.strb_x0(9, dst);
                break;
            }
            case IrKind::ExDeHl: {
                int de_off = static_cast<int>(offsetof(Z80CpuState, DE));
                int hl_off = static_cast<int>(offsetof(Z80CpuState, HL));
                w.ldrh_x0(9, de_off);
                w.ldrh_x0(10, hl_off);
                w.strh_x0(10, de_off);
                w.strh_x0(9, hl_off);
                break;
            }
            case IrKind::ExAfAf: {
                int af_off = static_cast<int>(offsetof(Z80CpuState, AF));
                int afp_off = static_cast<int>(offsetof(Z80CpuState, AF_));
                w.ldrh_x0(9, af_off);
                w.ldrh_x0(10, afp_off);
                w.strh_x0(10, af_off);
                w.strh_x0(9, afp_off);
                break;
            }
            case IrKind::Exx: {
                int bc_off = static_cast<int>(offsetof(Z80CpuState, BC));
                int bcp_off = static_cast<int>(offsetof(Z80CpuState, BC_));
                int de_off = static_cast<int>(offsetof(Z80CpuState, DE));
                int dep_off = static_cast<int>(offsetof(Z80CpuState, DE_));
                int hl_off = static_cast<int>(offsetof(Z80CpuState, HL));
                int hlp_off = static_cast<int>(offsetof(Z80CpuState, HL_));
                w.ldrh_x0(9, bc_off);
                w.ldrh_x0(10, bcp_off);
                w.strh_x0(10, bc_off);
                w.strh_x0(9, bcp_off);
                w.ldrh_x0(9, de_off);
                w.ldrh_x0(10, dep_off);
                w.strh_x0(10, de_off);
                w.strh_x0(9, dep_off);
                w.ldrh_x0(9, hl_off);
                w.ldrh_x0(10, hlp_off);
                w.strh_x0(10, hl_off);
                w.strh_x0(9, hlp_off);
                break;
            }
            case IrKind::AddHlRr: {
                int hl_off = static_cast<int>(offsetof(Z80CpuState, HL));
                int mp_off = static_cast<int>(offsetof(Z80CpuState, MemPtr));
                int rhs_off = a64_z80_reg16_offset(op.op0);
                if (rhs_off < 0) { if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                w.ldrh_x0(9, hl_off);
                w.add_w_imm(10, 9, 1);
                w.strh_x0(10, mp_off);
                w.ldrh_x0(11, rhs_off);
                w.add_w_reg(9, 9, 11);
                w.strh_x0(9, hl_off);
                break;
            }
            case IrKind::Z80nMulDE: {
                int d_off = static_cast<int>(offsetof(Z80CpuState, D));
                int e_off = static_cast<int>(offsetof(Z80CpuState, E));
                int de_off = static_cast<int>(offsetof(Z80CpuState, DE));
                w.ldrb_x0(9, d_off);
                w.ldrb_x0(10, e_off);
                w.mul_w(9, 9, 10);
                w.strh_x0(9, de_off);
                break;
            }
            case IrKind::Z80nAddHlA: {
                int hl_off = static_cast<int>(offsetof(Z80CpuState, HL));
                int a_off = static_cast<int>(offsetof(Z80CpuState, A));
                w.ldrh_x0(9, hl_off);
                w.ldrb_x0(10, a_off);
                w.add_w_reg(9, 9, 10);
                w.strh_x0(9, hl_off);
                break;
            }
            case IrKind::AluA_R: {
                if (op.op0 == 5 && op.op1 == 7) {
                    int a_off = static_cast<int>(offsetof(Z80CpuState, A));
                    int f_off = static_cast<int>(offsetof(Z80CpuState, F));
                    w.strb_x0(31, a_off); // WZR
                    if (!op.skip_flags) {
                        w.movz_w(9, 0x44u);
                        w.strb_x0(9, f_off);
                    }
                    break;
                }
                if (op.op0 == 7) break;
                int src = a64_z80_reg8_offset(op.op1);
                int a_off = static_cast<int>(offsetof(Z80CpuState, A));
                if (src < 0) { if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                w.ldrb_x0(9, a_off);
                w.ldrb_x0(10, src);
                if (op.op0 == 0) w.add_w_reg(9, 9, 10);
                else if (op.op0 == 2) w.sub_w_reg(9, 9, 10);
                else if (op.op0 == 4) w.and_w_reg(9, 9, 10);
                else if (op.op0 == 5) w.eor_w_reg(9, 9, 10);
                else w.orr_w_reg(9, 9, 10);
                w.strb_x0(9, a_off);
                break;
            }
            case IrKind::AluA_N: {
                if (op.op0 == 7) break;
                int a_off = static_cast<int>(offsetof(Z80CpuState, A));
                w.ldrb_x0(9, a_off);
                w.movz_w(10, op.op1);
                if (op.op0 == 0) w.add_w_reg(9, 9, 10);
                else if (op.op0 == 2) w.sub_w_reg(9, 9, 10);
                else if (op.op0 == 4) w.and_w_reg(9, 9, 10);
                else if (op.op0 == 5) w.eor_w_reg(9, 9, 10);
                else w.orr_w_reg(9, 9, 10);
                w.strb_x0(9, a_off);
                break;
            }
            case IrKind::LdR_HL: {
                int dst = a64_z80_reg8_offset(op.op0);
                if (dst < 0) { if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                int hl_off = static_cast<int>(offsetof(Z80CpuState, HL));
                uint32_t rp_off = static_cast<uint32_t>(offsetof(Z80CpuState, ReadPages));
                w.ldrh_x0(9, hl_off);
                w.ubfx_w_12_4(10, 9);
                w.add_x_imm(11, 0, rp_off);
                w.ldr_x_reg_lsl3(11, 11, 10);
                w.ubfx_w_0_12(10, 9);
                w.ldrb_reg(9, 11, 10);
                w.strb_x0(9, dst);
                break;
            }
            case IrKind::LdA_Indirect: {
                int a_off = static_cast<int>(offsetof(Z80CpuState, A));
                int mp_off = static_cast<int>(offsetof(Z80CpuState, MemPtr));
                uint32_t rp_off = static_cast<uint32_t>(offsetof(Z80CpuState, ReadPages));
                if (op.op0 == 0) {
                    w.ldrh_x0(9, static_cast<int>(offsetof(Z80CpuState, BC)));
                } else if (op.op0 == 1) {
                    w.ldrh_x0(9, static_cast<int>(offsetof(Z80CpuState, DE)));
                } else {
                    w.movz_w(9, op.imm16);
                }
                w.add_w_imm(12, 9, 1);
                w.strh_x0(12, mp_off);
                w.ubfx_w_12_4(10, 9);
                w.add_x_imm(11, 0, rp_off);
                w.ldr_x_reg_lsl3(11, 11, 10);
                w.ubfx_w_0_12(10, 9);
                w.ldrb_reg(9, 11, 10);
                w.strb_x0(9, a_off);
                break;
            }
            case IrKind::BitSetRes: {
                int cx = op.op0 >> 6;
                int cy = (op.op0 >> 3) & 7;
                int dst = a64_z80_reg8_offset(op.op0 & 7u);
                if (dst < 0) { if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                w.ldrb_x0(9, dst);
                w.movz_w(10, static_cast<uint16_t>(1u << cy));
                if (cx == 2) w.bic_w_reg(9, 9, 10);
                else w.orr_w_reg(9, 9, 10);
                w.strb_x0(9, dst);
                break;
            }
            case IrKind::JpNN:
            case IrKind::JrE:
                final_pc = op.imm16;
                break;
            case IrKind::JpCcNn:
            case IrKind::JrCcE:
            case IrKind::DjnzE:
                break;
            default:
                if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC);
                return nullptr;
        }
    }

    if (set_memptr) {
        w.movz_w(9, final_memptr);
        w.strh_x0(9, static_cast<int>(offsetof(Z80CpuState, MemPtr)));
    }
    if ((r_inc & 0x7Fu) != 0) {
        int r_off = static_cast<int>(offsetof(Z80CpuState, R));
        w.ldrb_x0(9, r_off);
        w.add_w_imm(10, 9, r_inc & 0x7Fu);
        w.bfxil_w_0_7(9, 10);
        w.strb_x0(9, r_off);
    }

    int pc_off = static_cast<int>(offsetof(Z80CpuState, PC));
    int t_off = static_cast<int>(offsetof(Z80CpuState, TStates));
    if (has_cond_branch) {
        const auto& br = ops[count - 1];
        const int f_off = static_cast<int>(offsetof(Z80CpuState, F));
        const int mp_off = static_cast<int>(offsetof(Z80CpuState, MemPtr));
        static constexpr uint16_t kCcMask[8] = { 0x40u, 0x40u, 0x01u, 0x01u, 0x04u, 0x04u, 0x80u, 0x80u };
        const uint16_t mask = kCcMask[br.op0 & 7u];
        const bool want_set = (br.op0 & 1u) != 0u;
        const uint32_t taken_t = total_t + ((br.kind == IrKind::JrCcE) ? 5u : 0u);
        w.ldrb_x0(9, f_off);
        w.movz_w(10, mask);
        w.and_w_reg(9, 9, 10);
        if (want_set) {
            w.cbz_w(9, 6);
        } else {
            w.cbnz_w(9, 6);
        }
        // Taken (5 words)
        w.movz_w(12, br.imm16);
        w.strh_x0(12, pc_off);
        w.strh_x0(12, mp_off);
        w.movz_w(10, static_cast<uint16_t>(taken_t));
        w.b_imm(4);
        // Not taken (3 words)
        w.movz_w(12, final_pc);
        w.strh_x0(12, pc_off);
        w.movz_w(10, static_cast<uint16_t>(total_t));
        // Tail
        w.ldrw_x0(12, t_off);
        w.add_w_reg(12, 12, 10);
        w.strw_x0(12, t_off);
        w.add_w_imm(0, 10, 0);
        w.ret();
    } else if (has_djnz_branch) {
        const auto& br = ops[count - 1];
        const int b_off = static_cast<int>(offsetof(Z80CpuState, B));
        const int mp_off = static_cast<int>(offsetof(Z80CpuState, MemPtr));
        const uint32_t taken_t = total_t;
        const uint32_t not_taken_t = (total_t >= 5u) ? (total_t - 5u) : total_t;
        w.ldrb_x0(9, b_off);
        w.sub_w_imm(9, 9, 1);
        w.uxtb_w(9, 9);
        w.strb_x0(9, b_off);
        w.cbz_w(9, 6);
        // Taken (5 words)
        w.movz_w(12, br.imm16);
        w.strh_x0(12, pc_off);
        w.strh_x0(12, mp_off);
        w.movz_w(10, static_cast<uint16_t>(taken_t));
        w.b_imm(4);
        // Not taken (3 words)
        w.movz_w(12, final_pc);
        w.strh_x0(12, pc_off);
        w.movz_w(10, static_cast<uint16_t>(not_taken_t));
        // Tail
        w.ldrw_x0(12, t_off);
        w.add_w_reg(12, 12, 10);
        w.strw_x0(12, t_off);
        w.add_w_imm(0, 10, 0);
        w.ret();
    } else {
        w.movz_w(9, final_pc);
        w.strh_x0(9, pc_off);
        w.ldrw_x0(9, t_off);
        w.add_w_imm(9, 9, total_t & 0xFFFu);
        w.strw_x0(9, t_off);
        w.movz_w(0, static_cast<uint16_t>(total_t));
        w.ret();
    }

    if (!w.ok) {
        if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC);
        return nullptr;
    }

    size_t code_bytes = w.words * 4u;
    uint8_t* exec_base = rx_buffer_ ? rx_buffer_ : buffer_;
    flush_dual_va_cache(buffer_ + aligned_cursor, exec_base + aligned_cursor, code_bytes);
    if (!rx_buffer_) mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC);
    NativeJitFn fn = reinterpret_cast<NativeJitFn>(exec_base + aligned_cursor);
    cursor_ = aligned_cursor + code_bytes;
    return fn;
}

#elif defined(_WIN32) && defined(_M_ARM64)

NativeJitEmitter::~NativeJitEmitter() { shutdown(); }
bool NativeJitEmitter::init(size_t) { ready_ = false; return false; }
void NativeJitEmitter::shutdown() { ready_ = false; }
void NativeJitEmitter::reset_cache() { cursor_ = 0; }
NativeJitFn NativeJitEmitter::compile_block(const DecodedOp*, size_t, const Z80CpuState&) { return nullptr; }

#endif

} // namespace storm::compiler
