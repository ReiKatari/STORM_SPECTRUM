#ifndef STORM_COMPILER_HPP
#define STORM_COMPILER_HPP

#include "storm_spectrum_core.h"
#include <array>
#include <cstddef>
#include <cstdint>
#include <vector>

namespace storm::compiler {

// Standard-layout Z80/Z80N CPU state directly accessed by C++ and native x64/ARM64 JIT emitters
struct alignas(64) Z80CpuState {
    // Primary registers (arranged as little-endian pairs)
    union { struct { uint8_t F, A; }; uint16_t AF; };
    union { struct { uint8_t C, B; }; uint16_t BC; };
    union { struct { uint8_t E, D; }; uint16_t DE; };
    union { struct { uint8_t L, H; }; uint16_t HL; };

    // Alternate registers
    union { struct { uint8_t F_, A_; }; uint16_t AF_; };
    union { struct { uint8_t C_, B_; }; uint16_t BC_; };
    union { struct { uint8_t E_, D_; }; uint16_t DE_; };
    union { struct { uint8_t L_, H_; }; uint16_t HL_; };

    // Index & control registers
    union { struct { uint8_t IXL, IXH; }; uint16_t IX; };
    union { struct { uint8_t IYL, IYH; }; uint16_t IY; };
    uint16_t SP;
    uint16_t PC;
    uint8_t  I;
    uint8_t  R;
    uint8_t  IFF1;
    uint8_t  IFF2;
    uint8_t  IM;
    uint8_t  Halted;
    uint8_t  IsZ80N;        // 1 for ZX Spectrum Next (Z80N opcodes enabled)
    uint8_t  ContendedMask; // Bitmask of contended 16KB slots
    uint16_t MemPtr;        // Internal WZ register (for MEMPTR/XF/YF accuracy)
    uint32_t TStates;
    uint32_t FrameCycles;

    // 4KB direct host-pointer fast-page table (16 slots covering 64KB Z80 space)
    // Null entry falls back to SlowRead/SlowWrite hardware handler.
    const uint8_t* ReadPages[16];
    uint8_t*       WritePages[16];
    uint8_t        PageIsRom[16];
    uint32_t       PageBankIds[16]; // Used as generation/key for RoRangeSlot & block tag
    uint32_t       BankGeneration;

    // 4-slot RoRangeSlot cache (STORM 3DS pattern) for fast ROM range verification
    struct RoRangeSlot {
        uint16_t start_addr;
        uint16_t end_addr;
        uint32_t bank_gen;
        uint8_t  valid;
    };
    RoRangeSlot RoCache[4];
    uint32_t    RoCursor;

    // Hardware callbacks
    void* UserCtx;
    uint8_t (*SlowRead)(void* ctx, uint16_t addr);
    void    (*SlowWrite)(void* ctx, uint16_t addr, uint8_t val);
    uint8_t (*PortIn)(void* ctx, uint16_t port);
    void    (*PortOut)(void* ctx, uint16_t port, uint8_t val);
    void    (*NextRegWrite)(void* ctx, uint8_t reg, uint8_t val);
    uint8_t (*NextRegRead)(void* ctx, uint8_t reg);
    void    (*OnSmcWrite)(void* ctx, uint16_t addr);
};

// Decoded Z80/Z80N IR instruction for Cached Block & Superinstruction execution
enum class IrKind : uint8_t {
    Standard = 0,
    Nop,
    LdR_R,
    LdR_N,
    LdRR_NN,
    IncR,
    DecR,
    IncRR,
    DecRR,
    AluA_R,       // op0: 0=ADD,1=ADC,2=SUB,3=SBC,4=AND,5=XOR,6=OR,7=CP
    AluA_N,
    ExDeHl,
    ExAfAf,
    Exx,
    AddHlRr,
    LdR_HL,
    LdHL_R,
    LdA_Indirect, // op0: 0=(BC), 1=(DE), 2=(nn)
    LdIndirect_A, // op0: 0=(BC), 1=(DE), 2=(nn)
    PushRr,
    PopRr,
    CallNn,
    JpNN,
    JpCcNn,
    JrE,
    JrCcE,
    DjnzE,
    Ret,
    RetCc,
    BitSetRes,    // op0: full CB opcode
    LdirBurst,
    LddrBurst,
    Z80nMulDE,
    Z80nAddHlA,
    Halt,
};

struct DecodedOp {
    uint16_t pc = 0;
    uint8_t  len = 1;
    uint8_t  base_t = 4;
    IrKind   kind = IrKind::Standard;
    uint8_t  op0 = 0;
    uint8_t  op1 = 0;
    uint16_t imm16 = 0;
    uint8_t  skip_flags = 0; // Flag liveness: 1 if flags overwritten before read
};

using NativeJitFn = uint32_t (*)(Z80CpuState* state);

struct CompiledBlock {
    uint16_t start_pc = 0;
    uint16_t end_pc = 0;
    uint32_t bank_tag = 0;
    uint32_t tstates_hint = 0;
    uint32_t ops_offset = 0;
    uint16_t ops_count = 0;
    uint8_t  valid = 0;
    uint8_t  is_rom = 0;
    NativeJitFn native_fn = nullptr;
};

class NativeJitEmitter {
public:
    NativeJitEmitter() = default;
    ~NativeJitEmitter();

    NativeJitEmitter(const NativeJitEmitter&) = delete;
    NativeJitEmitter& operator=(const NativeJitEmitter&) = delete;

    bool init(size_t capacity_bytes = 2 * 1024 * 1024);
    void shutdown();
    void reset_cache();

    bool is_executable_ready() const { return ready_; }
    uint32_t used_bytes() const { return static_cast<uint32_t>(cursor_); }
    uint32_t capacity_bytes() const { return static_cast<uint32_t>(capacity_); }

    // Attempt to compile a straight-line sequence of DecodedOps into native x64 or ARM64 code.
    // Returns nullptr if any op is unsupported by the native fast emitter (clean fallback to IR).
    NativeJitFn compile_block(const DecodedOp* ops, size_t count, const Z80CpuState& state);

private:
    uint8_t* buffer_ = nullptr;
    uint8_t* rx_buffer_ = nullptr;
    int      memfd_ = -1;
    size_t   capacity_ = 0;
    size_t   cursor_ = 0;
    bool     ready_ = false;
};

class alignas(64) StormZ80Compiler {
public:
    static constexpr size_t kBlockSlots = 65536;
    static constexpr size_t kSmcWords = 1024; // 65536 / 64 bits per word (64-byte line resolution)

    StormZ80Compiler();
    ~StormZ80Compiler();

    void reset();
    void set_mode(int mode);
    int  mode() const { return mode_; }

    // Invalidate compiled blocks overlapping [addr, addr + len)
    void invalidate_range(uint16_t addr, uint16_t len = 1);
    void invalidate_all();

    // Execute up to budget_tstates (or at least 1 instruction/block); returns T-states executed
    uint32_t run_cycles(Z80CpuState& state, uint32_t budget_tstates);

    // Execute a single instruction cleanly (used for IRQ / cycle-exact stepping)
    uint32_t step_single(Z80CpuState& state);

    // Trigger maskable interrupt / NMI
    uint32_t trigger_irq(Z80CpuState& state, uint8_t vector = 0xFF);
    uint32_t trigger_nmi(Z80CpuState& state);

    void get_stats(StormCompilerStats& out, float clock_mhz) const;

private:
    uint32_t execute_ir_block(Z80CpuState& state, const CompiledBlock& blk);
    const CompiledBlock* get_or_compile_block(Z80CpuState& state, uint16_t pc);
    bool is_rom_cached(Z80CpuState& state, uint16_t pc);

    int mode_ = STORM_JIT_STORM_COMPILER;
    std::vector<CompiledBlock> blocks_;
    CompiledBlock* l1_table_[kBlockSlots]{};
    uint32_t       l1_bank_gen_[kBlockSlots]{};
    std::vector<DecodedOp> op_arena_;
    std::array<uint64_t, kSmcWords> dirty_bitmap_{};
    NativeJitEmitter jit_;

    uint64_t compiled_blocks_ = 0;
    uint64_t native_jit_blocks_ = 0;
    uint64_t cache_hits_ = 0;
    uint64_t cache_misses_ = 0;
    uint64_t smc_invalidations_ = 0;
    uint64_t ro_rom_hits_ = 0;
    uint64_t instructions_retired_ = 0;
};

} // namespace storm::compiler

#endif // STORM_COMPILER_HPP
