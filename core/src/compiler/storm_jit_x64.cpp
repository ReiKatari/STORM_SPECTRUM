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
    // mov ax, word ptr [rcx + disp32]
    void mov_ax_rcx_disp(int disp) {
        emit8(0x66); emit8(0x8B); emit8(0x81); emit32(static_cast<uint32_t>(disp));
    }
    // mov dx, word ptr [rcx + disp32]
    void mov_dx_rcx_disp(int disp) {
        emit8(0x66); emit8(0x8B); emit8(0x91); emit32(static_cast<uint32_t>(disp));
    }
    // mov word ptr [rcx + disp32], ax
    void mov_rcx_disp_ax(int disp) {
        emit8(0x66); emit8(0x89); emit8(0x81); emit32(static_cast<uint32_t>(disp));
    }
    // mov word ptr [rcx + disp32], dx
    void mov_rcx_disp_dx(int disp) {
        emit8(0x66); emit8(0x89); emit8(0x91); emit32(static_cast<uint32_t>(disp));
    }
    // movzx eax, byte ptr [rcx + disp32]
    void movzx_eax_byte_rcx_disp(int disp) {
        emit8(0x0F); emit8(0xB6); emit8(0x81); emit32(static_cast<uint32_t>(disp));
    }
    // movzx edx, byte ptr [rcx + disp32]
    void movzx_edx_byte_rcx_disp(int disp) {
        emit8(0x0F); emit8(0xB6); emit8(0x91); emit32(static_cast<uint32_t>(disp));
    }
    // mov byte ptr [rcx + disp32], imm8
    void mov_rcx_disp_imm8(int disp, uint8_t imm) {
        emit8(0xC6); emit8(0x81); emit32(static_cast<uint32_t>(disp)); emit8(imm);
    }
    // mov word ptr [rcx + disp32], imm16
    void mov_rcx_disp_imm16(int disp, uint16_t imm) {
        emit8(0x66); emit8(0xC7); emit8(0x81); emit32(static_cast<uint32_t>(disp)); emit16(imm);
    }
    // inc/dec byte ptr [rcx + disp32]
    void inc_byte_rcx_disp(int disp) {
        emit8(0xFE); emit8(0x81); emit32(static_cast<uint32_t>(disp));
    }
    void dec_byte_rcx_disp(int disp) {
        emit8(0xFE); emit8(0x89); emit32(static_cast<uint32_t>(disp));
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
    size_t emit_jcc_rel8(uint8_t jcc_op) {
        emit8(jcc_op);
        size_t patch_pos = pos;
        emit8(0);
        return patch_pos;
    }
    size_t emit_jmp_rel8() {
        emit8(0xEB);
        size_t patch_pos = pos;
        emit8(0);
        return patch_pos;
    }
    void patch_rel8(size_t patch_pos) {
        if (!ok || patch_pos >= pos) return;
        intptr_t diff = static_cast<intptr_t>(pos) - static_cast<intptr_t>(patch_pos + 1);
        if (diff < -128 || diff > 127) { ok = false; return; }
        base[patch_pos] = static_cast<uint8_t>(static_cast<int8_t>(diff));
    }
};

} // namespace

NativeJitFn NativeJitEmitter::compile_block(const DecodedOp* ops, size_t count, const Z80CpuState& /*state*/) {
    if (!ready_ || !ops || count == 0 || count > 64) return nullptr;
    if (cursor_ + 1536 >= capacity_) return nullptr;

    // Special-case native DJNZ self-loop burst (10 FE)
    if (count == 1 && ops[0].kind == IrKind::DjnzE && ops[0].imm16 == ops[0].pc) {
        size_t aligned_cursor = (cursor_ + 15u) & ~size_t(15u);
        X64Writer w{ buffer_ + aligned_cursor, capacity_ - aligned_cursor };
        const int b_off = static_cast<int>(offsetof(Z80CpuState, B));
        const int r_off = static_cast<int>(offsetof(Z80CpuState, R));
        const int pc_off = static_cast<int>(offsetof(Z80CpuState, PC));
        const int mp_off = static_cast<int>(offsetof(Z80CpuState, MemPtr));
        const int ts_off = static_cast<int>(offsetof(Z80CpuState, TStates));

        // eax = b; edx = iters = (b > 1) ? min(b - 1, 64) : 0
        w.movzx_eax_byte_rcx_disp(b_off);
        w.emit8(0x31); w.emit8(0xD2);                         // xor edx, edx
        w.emit8(0x44); w.emit8(0x8D); w.emit8(0x40); w.emit8(0xFF); // lea r8d, [rax - 1]
        w.emit8(0x83); w.emit8(0xF8); w.emit8(0x01);          // cmp eax, 1
        w.emit8(0x41); w.emit8(0x0F); w.emit8(0x47); w.emit8(0xD0); // cmova edx, r8d
        w.emit8(0x41); w.emit8(0xB8); w.emit32(64u);          // mov r8d, 64
        w.emit8(0x44); w.emit8(0x39); w.emit8(0xC2);          // cmp edx, r8d
        w.emit8(0x41); w.emit8(0x0F); w.emit8(0x47); w.emit8(0xD0); // cmova edx, r8d

        // r8d = iters + 1; al = (uint8_t)(b - r8b); [rcx + B] = al
        w.emit8(0x44); w.emit8(0x8D); w.emit8(0x42); w.emit8(0x01); // lea r8d, [rdx + 1]
        w.emit8(0x44); w.emit8(0x28); w.emit8(0xC0);          // sub al, r8b
        w.mov_rcx_disp_al(b_off);

        // Update R preserving bit 7: R = (R & 0x80) | ((R + r8b) & 0x7F)
        w.emit8(0x44); w.emit8(0x8A); w.emit8(0x89); w.emit32(static_cast<uint32_t>(r_off));
        w.emit8(0x45); w.emit8(0x88); w.emit8(0xCA);          // mov r10b, r9b
        w.emit8(0x45); w.emit8(0x00); w.emit8(0xC1);          // add r9b, r8b
        w.emit8(0x41); w.emit8(0x80); w.emit8(0xE1); w.emit8(0x7F); // and r9b, 0x7F
        w.emit8(0x41); w.emit8(0x80); w.emit8(0xE2); w.emit8(0x80); // and r10b, 0x80
        w.emit8(0x45); w.emit8(0x08); w.emit8(0xD1);          // or r9b, r10b
        w.emit8(0x44); w.emit8(0x88); w.emit8(0x89); w.emit32(static_cast<uint32_t>(r_off));

        // edx = iters * 13; branch on al == 0
        w.emit8(0x6B); w.emit8(0xD2); w.emit8(0x0D);          // imul edx, edx, 13
        w.emit8(0x84); w.emit8(0xC0);                         // test al, al
        size_t jz_exit = w.emit_jcc_rel8(0x74);               // jz exit_loop
        w.mov_rcx_disp_imm16(pc_off, ops[0].pc);
        w.mov_rcx_disp_imm16(mp_off, ops[0].pc);
        w.emit8(0x83); w.emit8(0xC2); w.emit8(0x0D);          // add edx, 13
        size_t jmp_done = w.emit_jmp_rel8();
        w.patch_rel8(jz_exit);
        w.mov_rcx_disp_imm16(pc_off, static_cast<uint16_t>(ops[0].pc + 2));
        w.emit8(0x83); w.emit8(0xC2); w.emit8(0x08);          // add edx, 8
        w.patch_rel8(jmp_done);

        w.emit8(0x01); w.emit8(0x91); w.emit32(static_cast<uint32_t>(ts_off)); // add [rcx+TStates], edx
        w.emit8(0x89); w.emit8(0xD0);                         // mov eax, edx
        w.ret();

        if (!w.ok) return nullptr;
        FlushInstructionCache(GetCurrentProcess(), buffer_ + aligned_cursor, w.pos);
        NativeJitFn fn = reinterpret_cast<NativeJitFn>(buffer_ + aligned_cursor);
        cursor_ = aligned_cursor + w.pos;
        return fn;
    }

    // Straight-line / dead-flag / branch-terminated native subset
    uint32_t total_t = 0;
    uint32_t r_inc = 0;
    uint16_t next_pc = ops[0].pc;
    bool set_memptr = false;
    uint16_t final_memptr = 0;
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
                r_inc += 1u;
                break;
            case IrKind::Z80nMulDE:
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
            case IrKind::IncR: {
                int dst = z80_reg8_offset(op.op0);
                if (dst < 0) return nullptr;
                w.inc_byte_rcx_disp(dst);
                break;
            }
            case IrKind::DecR: {
                int dst = z80_reg8_offset(op.op0);
                if (dst < 0) return nullptr;
                w.dec_byte_rcx_disp(dst);
                break;
            }
            case IrKind::ExDeHl: {
                int de_off = static_cast<int>(offsetof(Z80CpuState, DE));
                int hl_off = static_cast<int>(offsetof(Z80CpuState, HL));
                w.mov_ax_rcx_disp(de_off);
                w.mov_dx_rcx_disp(hl_off);
                w.mov_rcx_disp_dx(de_off);
                w.mov_rcx_disp_ax(hl_off);
                break;
            }
            case IrKind::ExAfAf: {
                int af_off = static_cast<int>(offsetof(Z80CpuState, AF));
                int afp_off = static_cast<int>(offsetof(Z80CpuState, AF_));
                w.mov_ax_rcx_disp(af_off);
                w.mov_dx_rcx_disp(afp_off);
                w.mov_rcx_disp_dx(af_off);
                w.mov_rcx_disp_ax(afp_off);
                break;
            }
            case IrKind::AddHlRr: {
                int hl_off = static_cast<int>(offsetof(Z80CpuState, HL));
                int mp_off = static_cast<int>(offsetof(Z80CpuState, MemPtr));
                int rhs_off = z80_reg16_offset(op.op0);
                if (rhs_off < 0) return nullptr;
                w.mov_ax_rcx_disp(hl_off);
                w.emit8(0x8D); w.emit8(0x50); w.emit8(0x01); // lea edx, [rax + 1]
                w.mov_rcx_disp_dx(mp_off);
                if (rhs_off == hl_off) {
                    w.emit8(0x66); w.emit8(0x01); w.emit8(0xC0); // add ax, ax
                } else {
                    w.emit8(0x66); w.emit8(0x03); w.emit8(0x81); w.emit32(static_cast<uint32_t>(rhs_off)); // add ax, [rcx+rhs]
                }
                w.mov_rcx_disp_ax(hl_off);
                break;
            }
            case IrKind::Z80nMulDE: {
                int d_off = static_cast<int>(offsetof(Z80CpuState, D));
                int e_off = static_cast<int>(offsetof(Z80CpuState, E));
                int de_off = static_cast<int>(offsetof(Z80CpuState, DE));
                w.movzx_eax_byte_rcx_disp(d_off);
                w.movzx_edx_byte_rcx_disp(e_off);
                w.emit8(0x0F); w.emit8(0xAF); w.emit8(0xC2); // imul eax, edx
                w.mov_rcx_disp_ax(de_off);
                break;
            }
            case IrKind::AluA_R: {
                if (op.op0 == 5 && op.op1 == 7) {
                    int a_off = static_cast<int>(offsetof(Z80CpuState, A));
                    int f_off = static_cast<int>(offsetof(Z80CpuState, F));
                    w.mov_rcx_disp_imm8(a_off, 0);
                    if (!op.skip_flags) w.mov_rcx_disp_imm8(f_off, 0x44u);
                    break;
                }
                if (op.op0 == 7) break; // dead-flag CP is a register no-op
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
                if (op.op0 == 7) break; // dead-flag CP is a register no-op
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

    if (set_memptr) {
        w.mov_rcx_disp_imm16(static_cast<int>(offsetof(Z80CpuState, MemPtr)), final_memptr);
    }
    if ((r_inc & 0x7Fu) != 0) {
        int r_off = static_cast<int>(offsetof(Z80CpuState, R));
        w.mov_al_rcx_disp(r_off);
        w.emit8(0x88); w.emit8(0xC2);                         // mov dl, al
        w.emit8(0x04); w.emit8(static_cast<uint8_t>(r_inc & 0x7Fu)); // add al, r_inc
        w.emit8(0x24); w.emit8(0x7F);                         // and al, 0x7F
        w.emit8(0x80); w.emit8(0xE2); w.emit8(0x80);          // and dl, 0x80
        w.emit8(0x08); w.emit8(0xD0);                         // or al, dl
        w.mov_rcx_disp_al(r_off);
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
