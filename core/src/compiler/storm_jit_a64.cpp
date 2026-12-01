#include "storm_compiler.hpp"
#include <cstring>

#if defined(__aarch64__) || defined(_M_ARM64)
#if !defined(_WIN32)
#include <sys/mman.h>
#include <unistd.h>
#define STORM_HAS_A64_JIT 1
#endif
#endif

namespace storm::compiler {

#if defined(STORM_HAS_A64_JIT)

NativeJitEmitter::~NativeJitEmitter() {
    shutdown();
}

bool NativeJitEmitter::init(size_t capacity_bytes) {
    shutdown();
    void* mem = mmap(nullptr, capacity_bytes, PROT_READ | PROT_WRITE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    if (mem == MAP_FAILED) {
        ready_ = false;
        return false;
    }
    // Verify W^X toggle succeeds on this Android SELinux context
    if (mprotect(mem, capacity_bytes, PROT_READ | PROT_EXEC) != 0) {
        munmap(mem, capacity_bytes);
        ready_ = false;
        return false;
    }
    mprotect(mem, capacity_bytes, PROT_READ | PROT_WRITE);
    buffer_ = static_cast<uint8_t*>(mem);
    capacity_ = capacity_bytes;
    cursor_ = 0;
    ready_ = true;
    return true;
}

void NativeJitEmitter::shutdown() {
    if (buffer_) {
        munmap(buffer_, capacity_);
        buffer_ = nullptr;
    }
    capacity_ = 0;
    cursor_ = 0;
    ready_ = false;
}

void NativeJitEmitter::reset_cache() {
    if (buffer_) {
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
    void ret() { emit(0xD65F03C0u); }
};

} // namespace

NativeJitFn NativeJitEmitter::compile_block(const DecodedOp* ops, size_t count, const Z80CpuState&) {
    if (!ready_ || !ops || count == 0 || count > 64) return nullptr;
    if (cursor_ + 1024 >= capacity_) return nullptr;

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
    if (mprotect(buffer_, capacity_, PROT_READ | PROT_WRITE) != 0) return nullptr;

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
                if (dst < 0 || src < 0) { mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                if (dst != src) {
                    w.ldrb_x0(9, src);
                    w.strb_x0(9, dst);
                }
                break;
            }
            case IrKind::LdR_N: {
                int dst = a64_z80_reg8_offset(op.op0);
                if (dst < 0) { mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                w.movz_w(9, op.op1);
                w.strb_x0(9, dst);
                break;
            }
            case IrKind::LdRR_NN: {
                int dst = a64_z80_reg16_offset(op.op0);
                if (dst < 0) { mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                w.movz_w(9, op.imm16);
                w.strh_x0(9, dst);
                break;
            }
            case IrKind::IncRR: {
                int dst = a64_z80_reg16_offset(op.op0);
                if (dst < 0) { mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                w.ldrh_x0(9, dst);
                w.add_w_imm(9, 9, 1);
                w.strh_x0(9, dst);
                break;
            }
            case IrKind::DecRR: {
                int dst = a64_z80_reg16_offset(op.op0);
                if (dst < 0) { mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC); return nullptr; }
                w.ldrh_x0(9, dst);
                w.sub_w_imm(9, 9, 1);
                w.strh_x0(9, dst);
                break;
            }
            case IrKind::JpNN:
            case IrKind::JrE:
                final_pc = op.imm16;
                break;
            default:
                mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC);
                return nullptr;
        }
    }

    w.movz_w(9, final_pc);
    w.strh_x0(9, static_cast<int>(offsetof(Z80CpuState, PC)));
    int t_off = static_cast<int>(offsetof(Z80CpuState, TStates));
    w.ldrw_x0(9, t_off);
    w.add_w_imm(9, 9, total_t & 0xFFFu);
    w.strw_x0(9, t_off);
    w.movz_w(0, static_cast<uint16_t>(total_t));
    w.ret();

    if (!w.ok) {
        mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC);
        return nullptr;
    }

    size_t code_bytes = w.words * 4u;
    __builtin___clear_cache(reinterpret_cast<char*>(buffer_ + aligned_cursor),
                            reinterpret_cast<char*>(buffer_ + aligned_cursor + code_bytes));
    mprotect(buffer_, capacity_, PROT_READ | PROT_EXEC);
    NativeJitFn fn = reinterpret_cast<NativeJitFn>(buffer_ + aligned_cursor);
    cursor_ = aligned_cursor + code_bytes;
    return fn;
}

#endif

} // namespace storm::compiler
