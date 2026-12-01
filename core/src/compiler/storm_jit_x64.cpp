#include "storm_compiler.hpp"
#include <algorithm>
#include <cstring>

#if defined(_WIN32) && (defined(_M_X64) || defined(__x86_64__))
#define STORM_HAS_X64_JIT 1
#include <windows.h>
#endif

namespace storm::compiler {

#if defined(STORM_HAS_X64_JIT)

NativeJitEmitter::~NativeJitEmitter() {
    shutdown();
}

bool NativeJitEmitter::init(size_t capacity_bytes) {
    shutdown();
    buffer_ = static_cast<uint8_t*>(VirtualAlloc(nullptr, capacity_bytes, MEM_COMMIT | MEM_RESERVE, PAGE_EXECUTE_READWRITE));
    if (!buffer_) {
        ready_ = false;
        return false;
    }
    capacity_ = capacity_bytes;
    cursor_ = 0;
    ready_ = true;
    return true;
}

void NativeJitEmitter::shutdown() {
    if (buffer_) {
        VirtualFree(buffer_, 0, MEM_RELEASE);
        buffer_ = nullptr;
    }
    capacity_ = 0;
    cursor_ = 0;
    ready_ = false;
}

void NativeJitEmitter::reset_cache() {
    cursor_ = 0;
}

namespace {

// Map Z80 reg index (0:B,1:C,2:D,3:E,4:H,5:L,7:A) to byte offset in Z80CpuState
inline int z80_reg8_offset(uint8_t r) {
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

inline int z80_reg16_offset(uint8_t rr) {
    switch (rr & 3u) {
        case 0: return static_cast<int>(offsetof(Z80CpuState, BC));
        case 1: return static_cast<int>(offsetof(Z80CpuState, DE));
        case 2: return static_cast<int>(offsetof(Z80CpuState, HL));
        case 3: return static_cast<int>(offsetof(Z80CpuState, SP));
        default: return -1;
    }
}

class X64Writer {
public:
    uint8_t* base;
    size_t   cap;
    size_t   pos = 0;
    bool     ok = true;

    void emit8(uint8_t v) {
        if (pos + 1 > cap) { ok = false; return; }
        base[pos++] = v;
    }
    void emit16(uint16_t v) {
        if (pos + 2 > cap) { ok = false; return; }
        std::memcpy(base + pos, &v, 2);
        pos += 2;
    }
    void emit32(uint32_t v) {
        if (pos + 4 > cap) { ok = false; return; }
        std::memcpy(base + pos, &v, 4);
        pos += 4;
    }

    // mov al, [rcx + disp32]
    void mov_al_rcx_disp(int disp) {
        emit8(0x8A); emit8(0x81); emit32(static_cast<uint32_t>(disp));
    }
    // mov [rcx + disp32], al
    void mov_rcx_disp_al(int disp) {
        emit8(0x88); emit8(0x81); emit32(static_cast<uint32_t>(disp));
    }
    // mov byte ptr [rcx + disp32], imm8
    void mov_rcx_disp_imm8(int disp, uint8_t imm) {
        emit8(0xC6); emit8(0x81); emit32(static_cast<uint32_t>(disp)); emit8(imm);
    }
    // mov word ptr [rcx + disp32], imm16
    void mov_rcx_disp_imm16(int disp, uint16_t imm) {
        emit8(0x66); emit8(0xC7); emit8(0x81); emit32(static_cast<uint32_t>(disp)); emit16(imm);
    }
    // inc/dec word ptr [rcx + disp32]
    void inc_word_rcx_disp(int disp) {
        emit8(0x66); emit8(0xFF); emit8(0x81); emit32(static_cast<uint32_t>(disp));
    }
    void dec_word_rcx_disp(int disp) {
        emit8(0x66); emit8(0xFF); emit8(0x89); emit32(static_cast<uint32_t>(disp));
    }
    // add dword ptr [rcx + disp32], imm32
    void add_dword_rcx_disp(int disp, uint32_t imm) {
        emit8(0x81); emit8(0x81); emit32(static_cast<uint32_t>(disp)); emit32(imm);
    }
    // mov eax, imm32
    void mov_eax_imm32(uint32_t imm) {
        emit8(0xB8); emit32(imm);
    }
    // ret
    void ret() {
        emit8(0xC3);
    }
};

} // namespace

NativeJitFn NativeJitEmitter::compile_block(const DecodedOp* ops, size_t count, const Z80CpuState& /*state*/) {
    if (!ready_ || !ops || count == 0 || count > 64) return nullptr;
    if (cursor_ + 1024 >= capacity_) return nullptr;

    // Only native-compile blocks whose ops are in the fast straight-line / dead-flag subset
    uint32_t total_t = 0;
    uint16_t next_pc = ops[0].pc;
    for (size_t i = 0; i < count; ++i) {
        const auto& op = ops[i];
        switch (op.kind) {
            case IrKind::Nop:
            case IrKind::LdR_R:
            case IrKind::LdR_N:
            case IrKind::LdRR_NN:
            case IrKind::IncRR:
            case IrKind::DecRR:
                break;
            case IrKind::AluA_R:
            case IrKind::AluA_N:
                // Fast native path for dead-flag XOR/AND/OR/ADD/SUB (common register-clearing & arithmetic)
                if (!op.skip_flags) return nullptr;
                if (op.op0 != 0 && op.op0 != 2 && op.op0 != 4 && op.op0 != 5 && op.op0 != 6) return nullptr;
                break;
            case IrKind::JpNN:
            case IrKind::JrE:
                if (i + 1 != count) return nullptr;
                break;
            default:
                return nullptr;
        }
        total_t += op.base_t;
        next_pc = static_cast<uint16_t>(op.pc + op.len);
    }

    size_t aligned_cursor = (cursor_ + 15u) & ~size_t(15u);
    X64Writer w{ buffer_ + aligned_cursor, capacity_ - aligned_cursor };

    uint16_t final_pc = next_pc;
    for (size_t i = 0; i < count; ++i) {
        const auto& op = ops[i];
        switch (op.kind) {
            case IrKind::Nop:
                break;
            case IrKind::LdR_R: {
                int dst = z80_reg8_offset(op.op0);
                int src = z80_reg8_offset(op.op1);
                if (dst < 0 || src < 0) return nullptr;
                if (dst != src) {
                    w.mov_al_rcx_disp(src);
                    w.mov_rcx_disp_al(dst);
                }
                break;
            }
            case IrKind::LdR_N: {
                int dst = z80_reg8_offset(op.op0);
                if (dst < 0) return nullptr;
                w.mov_rcx_disp_imm8(dst, op.op1);
                break;
            }
            case IrKind::LdRR_NN: {
                int dst = z80_reg16_offset(op.op0);
                if (dst < 0) return nullptr;
                w.mov_rcx_disp_imm16(dst, op.imm16);
                break;
            }
            case IrKind::IncRR: {
                int dst = z80_reg16_offset(op.op0);
                if (dst < 0) return nullptr;
                w.inc_word_rcx_disp(dst);
                break;
            }
            case IrKind::DecRR: {
                int dst = z80_reg16_offset(op.op0);
                if (dst < 0) return nullptr;
                w.dec_word_rcx_disp(dst);
                break;
            }
            case IrKind::AluA_R: {
                int src = z80_reg8_offset(op.op1);
                int a_off = static_cast<int>(offsetof(Z80CpuState, A));
                if (src < 0) return nullptr;
                w.mov_al_rcx_disp(src);
                uint8_t alu_opc = (op.op0 == 0) ? 0x00 // add [rcx+A], al
                                : (op.op0 == 2) ? 0x28 // sub [rcx+A], al
                                : (op.op0 == 4) ? 0x20 // and [rcx+A], al
                                : (op.op0 == 5) ? 0x30 // xor [rcx+A], al
                                :                 0x08; // or  [rcx+A], al
                w.emit8(alu_opc); w.emit8(0x81); w.emit32(static_cast<uint32_t>(a_off));
                break;
            }
            case IrKind::AluA_N: {
                int a_off = static_cast<int>(offsetof(Z80CpuState, A));
                uint8_t modrm = (op.op0 == 0) ? 0x81
                              : (op.op0 == 2) ? 0xA9
                              : (op.op0 == 4) ? 0xA1
                              : (op.op0 == 5) ? 0xB1
                              :                 0x89;
                w.emit8(0x80); w.emit8(modrm); w.emit32(static_cast<uint32_t>(a_off)); w.emit8(op.op1);
                break;
            }
            case IrKind::JpNN:
            case IrKind::JrE:
                final_pc = op.imm16;
                break;
            default:
                return nullptr;
        }
    }

    w.mov_rcx_disp_imm16(static_cast<int>(offsetof(Z80CpuState, PC)), final_pc);
    w.add_dword_rcx_disp(static_cast<int>(offsetof(Z80CpuState, TStates)), total_t);
    w.mov_eax_imm32(total_t);
    w.ret();

    if (!w.ok) return nullptr;
    FlushInstructionCache(GetCurrentProcess(), buffer_ + aligned_cursor, w.pos);
    NativeJitFn fn = reinterpret_cast<NativeJitFn>(buffer_ + aligned_cursor);
    cursor_ = aligned_cursor + w.pos;
    return fn;
}

#elif !defined(__aarch64__) && !defined(_M_ARM64)

// Generic non-x64 / non-ARM64 fallback (32-bit ARMv7a uses Threaded Superinstructions)
NativeJitEmitter::~NativeJitEmitter() { shutdown(); }
bool NativeJitEmitter::init(size_t) { ready_ = false; return false; }
void NativeJitEmitter::shutdown() { ready_ = false; }
void NativeJitEmitter::reset_cache() { cursor_ = 0; }
NativeJitFn NativeJitEmitter::compile_block(const DecodedOp*, size_t, const Z80CpuState&) { return nullptr; }

#endif

} // namespace storm::compiler
