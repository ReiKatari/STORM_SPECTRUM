cmake_minimum_required(VERSION 3.22)
project(storm_spectrum_core LANGUAGES C CXX)

# STORM Fast-Build: auto-enable sccache / ccache compiler launcher for Android NDK & non-MSVC builds
if((ANDROID OR NOT MSVC) AND NOT CMAKE_C_COMPILER_LAUNCHER AND NOT CMAKE_CXX_COMPILER_LAUNCHER)
    find_program(STORM_SCCACHE_BIN
        NAMES sccache sccache.exe ccache ccache.exe
        PATHS
            "$ENV{LOCALAPPDATA}/Microsoft/WinGet/Packages/Mozilla.sccache_Microsoft.Winget.Source_8wekyb3d8bbwe/sccache-v0.21.0-x86_64-pc-windows-msvc"
            "$ENV{LOCALAPPDATA}/Microsoft/WinGet/Links"
        NO_CMAKE_FIND_ROOT_PATH
    )
    if(STORM_SCCACHE_BIN)
        message(STATUS "STORM SPECTRUM: enabling compiler cache (${STORM_SCCACHE_BIN})")
        set(CMAKE_C_COMPILER_LAUNCHER "${STORM_SCCACHE_BIN}")
        set(CMAKE_CXX_COMPILER_LAUNCHER "${STORM_SCCACHE_BIN}")
    endif()
endif()

set(CMAKE_C_STANDARD 11)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)

option(STORM_SPECTRUM_BUILD_TESTS "Build core_smoke_test executable" ON)

if(NOT MSVC)
    add_compile_options($<$<NOT:$<CONFIG:Debug>>:-O3> $<$<NOT:$<CONFIG:Debug>>:-fno-math-errno> $<$<NOT:$<CONFIG:Debug>>:-fno-trapping-math> $<$<NOT:$<CONFIG:Debug>>:-fomit-frame-pointer>)
endif()

if(MSVC)
    # Strict IEEE 754 precision (/fp:precise), zero fast-math per STORM Anti-Regression Standard
    add_compile_options(/utf-8 /EHsc /MP2 /fp:precise /wd4244 /wd4267 /wd4146 /wd4996 /wd4018 /wd4200 /wd4101 /wd4305 /wd4805 /wd4141 $<$<NOT:$<CONFIG:Debug>>:/O2> $<$<NOT:$<CONFIG:Debug>>:/Oi> $<$<NOT:$<CONFIG:Debug>>:/Ot> $<$<NOT:$<CONFIG:Debug>>:/Gy>)
    add_link_options($<$<NOT:$<CONFIG:Debug>>:/OPT:REF> $<$<NOT:$<CONFIG:Debug>>:/OPT:ICF>)
    add_compile_definitions(_CRT_SECURE_NO_WARNINGS _CRT_NONSTDC_NO_WARNINGS NOMINMAX WIN32_LEAN_AND_MEAN)
else()
    add_compile_options(-Wno-unused-parameter -Wno-sign-compare -Wno-deprecated-declarations -Wno-incompatible-pointer-types)
endif()

set(THIRDPARTY_DIR "${CMAKE_CURRENT_SOURCE_DIR}/third_party")
set(MSVC_COMPAT_DIR "${CMAKE_CURRENT_SOURCE_DIR}/compat/msvc")

# ------------------------------------------------------------------------------
# 1. Shared zlib + minizip + bzip2
# ------------------------------------------------------------------------------
set(FUSE_DIR "${THIRDPARTY_DIR}/fuse")
add_library(storm_zlib STATIC
    "${FUSE_DIR}/zlib/adler32.c"
    "${FUSE_DIR}/zlib/compress.c"
    "${FUSE_DIR}/zlib/crc32.c"
    "${FUSE_DIR}/zlib/deflate.c"
    "${FUSE_DIR}/zlib/gzclose.c"
    "${FUSE_DIR}/zlib/gzlib.c"
    "${FUSE_DIR}/zlib/gzread.c"
    "${FUSE_DIR}/zlib/gzwrite.c"
    "${FUSE_DIR}/zlib/infback.c"
    "${FUSE_DIR}/zlib/inffast.c"
    "${FUSE_DIR}/zlib/inflate.c"
    "${FUSE_DIR}/zlib/inftrees.c"
    "${FUSE_DIR}/zlib/trees.c"
    "${FUSE_DIR}/zlib/uncompr.c"
    "${FUSE_DIR}/zlib/zutil.c"
    "${FUSE_DIR}/zlib/contrib/minizip/unzip.c"
    "${FUSE_DIR}/zlib/contrib/minizip/ioapi.c"
)
target_include_directories(storm_zlib PUBLIC "${FUSE_DIR}/zlib" "${FUSE_DIR}/zlib/contrib/minizip")
if(MSVC)
    target_include_directories(storm_zlib PRIVATE "${MSVC_COMPAT_DIR}")
else()
    target_compile_definitions(storm_zlib PRIVATE HAVE_UNISTD_H=1)
endif()

add_library(storm_bzip2 STATIC
    "${FUSE_DIR}/bzip2/blocksort.c"
    "${FUSE_DIR}/bzip2/huffman.c"
    "${FUSE_DIR}/bzip2/crctable.c"
    "${FUSE_DIR}/bzip2/randtable.c"
    "${FUSE_DIR}/bzip2/compress.c"
    "${FUSE_DIR}/bzip2/decompress.c"
    "${FUSE_DIR}/bzip2/bzlib.c"
)
target_include_directories(storm_bzip2 PUBLIC "${FUSE_DIR}/bzip2")

# ------------------------------------------------------------------------------
# 2. rcheevos (RetroAchievements hashing + runtime)
# ------------------------------------------------------------------------------
file(GLOB_RECURSE RCHEEVOS_SRC
    "${THIRDPARTY_DIR}/rcheevos/src/api/*.c"
    "${THIRDPARTY_DIR}/rcheevos/src/hash/*.c"
    "${THIRDPARTY_DIR}/rcheevos/src/runtime/*.c"
    "${THIRDPARTY_DIR}/rcheevos/src/util/*.c"
)
add_library(rcheevos STATIC ${RCHEEVOS_SRC})
target_include_directories(rcheevos
    PUBLIC "${THIRDPARTY_DIR}/rcheevos/include"
    PRIVATE "${THIRDPARTY_DIR}/rcheevos/src"
)
target_compile_definitions(rcheevos PRIVATE RC_HASH_NO_DISC RC_HASH_NO_ENCRYPTED)

# ------------------------------------------------------------------------------
# 3. Engine: Fuse + libspectrum (ZX Spectrum 16K..+3e/Timex, Pentagon, Scorpion)
# ------------------------------------------------------------------------------
set(FUSE_C_SRC
    "${FUSE_DIR}/src/coreopt.c"
    "${FUSE_DIR}/src/missing.c"
    "${FUSE_DIR}/src/compat/dir.c"
    "${FUSE_DIR}/src/compat/display.c"
    "${FUSE_DIR}/src/compat/fat.c"
    "${FUSE_DIR}/src/compat/file.c"
    "${FUSE_DIR}/src/compat/joystick.c"
    "${FUSE_DIR}/src/compat/keyboard.c"
    "${FUSE_DIR}/src/compat/mouse.c"
    "${FUSE_DIR}/src/compat/osname.c"
    "${FUSE_DIR}/src/compat/paths.c"
    "${FUSE_DIR}/src/compat/sound.c"
    "${FUSE_DIR}/src/compat/timer.c"
    "${FUSE_DIR}/src/compat/ui.c"
    "${FUSE_DIR}/fuse/infrastructure/startup_manager.c"
    "${FUSE_DIR}/fuse/debugger/breakpoint.c"
    "${FUSE_DIR}/fuse/debugger/command.c"
    "${FUSE_DIR}/fuse/debugger/commandl.c"
    "${FUSE_DIR}/fuse/debugger/commandy.c"
    "${FUSE_DIR}/fuse/debugger/debugger.c"
    "${FUSE_DIR}/fuse/debugger/disassemble.c"
    "${FUSE_DIR}/fuse/debugger/event.c"
    "${FUSE_DIR}/fuse/debugger/expression.c"
    "${FUSE_DIR}/fuse/debugger/variable.c"
    "${FUSE_DIR}/fuse/debugger/system_variable.c"
    "${FUSE_DIR}/fuse/machines/machines_periph.c"
    "${FUSE_DIR}/fuse/machines/pentagon.c"
    "${FUSE_DIR}/fuse/machines/pentagon512.c"
    "${FUSE_DIR}/fuse/machines/pentagon1024.c"
    "${FUSE_DIR}/fuse/machines/scorpion.c"
    "${FUSE_DIR}/fuse/machines/spec128.c"
    "${FUSE_DIR}/fuse/machines/spec16.c"
    "${FUSE_DIR}/fuse/machines/spec48.c"
    "${FUSE_DIR}/fuse/machines/spec48_ntsc.c"
    "${FUSE_DIR}/fuse/machines/specplus2.c"
    "${FUSE_DIR}/fuse/machines/spec_se.c"
    "${FUSE_DIR}/fuse/machines/specplus2a.c"
    "${FUSE_DIR}/fuse/machines/specplus3.c"
    "${FUSE_DIR}/fuse/machines/specplus3e.c"
    "${FUSE_DIR}/fuse/machines/tc2048.c"
    "${FUSE_DIR}/fuse/machines/tc2068.c"
    "${FUSE_DIR}/fuse/machines/ts2068.c"
    "${FUSE_DIR}/fuse/peripherals/disk/beta.c"
    "${FUSE_DIR}/fuse/peripherals/disk/crc.c"
    "${FUSE_DIR}/fuse/peripherals/disk/disciple.c"
    "${FUSE_DIR}/fuse/peripherals/disk/disk.c"
    "${FUSE_DIR}/fuse/peripherals/disk/fdd.c"
    "${FUSE_DIR}/fuse/peripherals/disk/opus.c"
    "${FUSE_DIR}/fuse/peripherals/disk/plusd.c"
    "${FUSE_DIR}/fuse/peripherals/disk/upd_fdc.c"
    "${FUSE_DIR}/fuse/peripherals/disk/wd_fdc.c"
    "${FUSE_DIR}/fuse/peripherals/disk/didaktik.c"
    "${FUSE_DIR}/fuse/peripherals/disk/trdos.c"
    "${FUSE_DIR}/fuse/peripherals/flash/am29f010.c"
    "${FUSE_DIR}/fuse/peripherals/ide/divide.c"
    "${FUSE_DIR}/fuse/peripherals/ide/ide.c"
    "${FUSE_DIR}/fuse/peripherals/ide/simpleide.c"
    "${FUSE_DIR}/fuse/peripherals/ide/zxatasp.c"
    "${FUSE_DIR}/fuse/peripherals/ide/zxcf.c"
    "${FUSE_DIR}/fuse/peripherals/ide/divmmc.c"
    "${FUSE_DIR}/fuse/peripherals/ide/divxxx.c"
    "${FUSE_DIR}/fuse/peripherals/ide/zxmmc.c"
    "${FUSE_DIR}/fuse/peripherals/ay.c"
    "${FUSE_DIR}/fuse/peripherals/dck.c"
    "${FUSE_DIR}/fuse/peripherals/fuller.c"
    "${FUSE_DIR}/fuse/peripherals/if1.c"
    "${FUSE_DIR}/fuse/peripherals/if2.c"
    "${FUSE_DIR}/fuse/peripherals/joystick.c"
    "${FUSE_DIR}/fuse/peripherals/kempmouse.c"
    "${FUSE_DIR}/fuse/peripherals/melodik.c"
    "${FUSE_DIR}/fuse/peripherals/printer.c"
    "${FUSE_DIR}/fuse/peripherals/scld.c"
    "${FUSE_DIR}/fuse/peripherals/speccyboot.c"
    "${FUSE_DIR}/fuse/peripherals/specdrum.c"
    "${FUSE_DIR}/fuse/peripherals/spectranet.c"
    "${FUSE_DIR}/fuse/peripherals/ula.c"
    "${FUSE_DIR}/fuse/peripherals/multiface.c"
    "${FUSE_DIR}/fuse/peripherals/ttx2000s.c"
    "${FUSE_DIR}/fuse/peripherals/usource.c"
    "${FUSE_DIR}/fuse/peripherals/covox.c"
    "${FUSE_DIR}/fuse/peripherals/sound/sp0256.c"
    "${FUSE_DIR}/fuse/peripherals/sound/uspeech.c"
    "${FUSE_DIR}/fuse/pokefinder/pokefinder.c"
    "${FUSE_DIR}/fuse/pokefinder/pokemem.c"
    "${FUSE_DIR}/fuse/sound/blipbuffer.c"
    "${FUSE_DIR}/fuse/timer/timer.c"
    "${FUSE_DIR}/fuse/timer/native.c"
    "${FUSE_DIR}/fuse/unittests/unittests.c"
    "${FUSE_DIR}/fuse/z80/z80.c"
    "${FUSE_DIR}/fuse/z80/z80_ops.c"
    "${FUSE_DIR}/fuse/z80/z80_debugger_variables.c"
    "${FUSE_DIR}/fuse/display.c"
    "${FUSE_DIR}/fuse/event.c"
    "${FUSE_DIR}/src/fuse/fuse.c"
    "${FUSE_DIR}/fuse/input.c"
    "${FUSE_DIR}/fuse/keyboard.c"
    "${FUSE_DIR}/fuse/loader.c"
    "${FUSE_DIR}/fuse/machine.c"
    "${FUSE_DIR}/fuse/memory_pages.c"
    "${FUSE_DIR}/fuse/mempool.c"
    "${FUSE_DIR}/fuse/module.c"
    "${FUSE_DIR}/fuse/periph.c"
    "${FUSE_DIR}/fuse/psg.c"
    "${FUSE_DIR}/fuse/rectangle.c"
    "${FUSE_DIR}/fuse/rzx.c"
    "${FUSE_DIR}/src/fuse/settings.c"
    "${FUSE_DIR}/src/fuse/options_enumerate.c"
    "${FUSE_DIR}/fuse/slt.c"
    "${FUSE_DIR}/src/fuse/snapshot.c"
    "${FUSE_DIR}/fuse/sound.c"
    "${FUSE_DIR}/fuse/spectrum.c"
    "${FUSE_DIR}/fuse/tape.c"
    "${FUSE_DIR}/src/fuse/ui.c"
    "${FUSE_DIR}/fuse/uidisplay.c"
    "${FUSE_DIR}/src/fuse/utils.c"
    "${FUSE_DIR}/fuse/phantom_typist.c"
    "${FUSE_DIR}/fuse/uimedia.c"
    "${FUSE_DIR}/fuse/svg.c"
    "${FUSE_DIR}/libspectrum/buffer.c"
    "${FUSE_DIR}/libspectrum/bzip2.c"
    "${FUSE_DIR}/libspectrum/creator.c"
    "${FUSE_DIR}/libspectrum/crypto.c"
    "${FUSE_DIR}/libspectrum/csw.c"
    "${FUSE_DIR}/libspectrum/dck.c"
    "${FUSE_DIR}/libspectrum/ide.c"
    "${FUSE_DIR}/libspectrum/libspectrum.c"
    "${FUSE_DIR}/libspectrum/memory.c"
    "${FUSE_DIR}/libspectrum/microdrive.c"
    "${FUSE_DIR}/libspectrum/myglib/garray.c"
    "${FUSE_DIR}/libspectrum/myglib/ghash.c"
    "${FUSE_DIR}/libspectrum/myglib/gslist.c"
    "${FUSE_DIR}/libspectrum/plusd.c"
    "${FUSE_DIR}/libspectrum/pzx_read.c"
    "${FUSE_DIR}/libspectrum/rzx.c"
    "${FUSE_DIR}/libspectrum/sna.c"
    "${FUSE_DIR}/libspectrum/snapshot.c"
    "${FUSE_DIR}/libspectrum/snap_accessors.c"
    "${FUSE_DIR}/libspectrum/snp.c"
    "${FUSE_DIR}/libspectrum/sp.c"
    "${FUSE_DIR}/libspectrum/symbol_table.c"
    "${FUSE_DIR}/libspectrum/szx.c"
    "${FUSE_DIR}/libspectrum/tap.c"
    "${FUSE_DIR}/libspectrum/tape.c"
    "${FUSE_DIR}/libspectrum/tape_accessors.c"
    "${FUSE_DIR}/libspectrum/tape_block.c"
    "${FUSE_DIR}/libspectrum/tape_set.c"
    "${FUSE_DIR}/libspectrum/timings.c"
    "${FUSE_DIR}/libspectrum/tzx_read.c"
    "${FUSE_DIR}/libspectrum/tzx_write.c"
    "${FUSE_DIR}/libspectrum/utilities.c"
    "${FUSE_DIR}/libspectrum/warajevo_read.c"
    "${FUSE_DIR}/libspectrum/wav.c"
    "${FUSE_DIR}/libspectrum/z80.c"
    "${FUSE_DIR}/libspectrum/z80em.c"
    "${FUSE_DIR}/libspectrum/zlib.c"
    "${FUSE_DIR}/libspectrum/zxs.c"
    "${FUSE_DIR}/libspectrum/mmc.c"
    "${FUSE_DIR}/libspectrum/zip.c"
    "${FUSE_DIR}/src/fuse/getopt.c"
    "${FUSE_DIR}/src/fuse/getopt1.c"
    "${FUSE_DIR}/deps/libretro-common/compat/compat_posix_string.c"
    "${FUSE_DIR}/deps/libretro-common/compat/compat_strl.c"
    "${FUSE_DIR}/deps/libretro-common/compat/fopen_utf8.c"
    "${FUSE_DIR}/deps/libretro-common/encodings/encoding_utf.c"
    "${FUSE_DIR}/deps/libretro-common/file/file_path.c"
    "${FUSE_DIR}/deps/libretro-common/file/file_path_io.c"
    "${FUSE_DIR}/deps/libretro-common/streams/file_stream.c"
    "${FUSE_DIR}/deps/libretro-common/time/rtime.c"
    "${FUSE_DIR}/deps/libretro-common/vfs/vfs_implementation.c"
)

add_library(engine_fuse STATIC ${FUSE_C_SRC} src/engines/engine_fuse.cpp)
target_include_directories(engine_fuse
    PRIVATE
        "${CMAKE_CURRENT_SOURCE_DIR}/include"
        "${CMAKE_CURRENT_SOURCE_DIR}/src"
        $<$<BOOL:${MSVC}>:${MSVC_COMPAT_DIR}>
    PUBLIC
        "${FUSE_DIR}/deps/libretro-common/include"
        "${FUSE_DIR}"
        "${FUSE_DIR}/src"
        "${FUSE_DIR}/src/compat"
        "${FUSE_DIR}/fuse"
        "${FUSE_DIR}/fuse/compat"
        "${FUSE_DIR}/libspectrum"
)
target_compile_definitions(engine_fuse PRIVATE
    HAVE_CONFIG_H=1
    LIBSPECTRUM_EXPORTS=0
    GIT_VERSION="1.0.0"
    VFS_FRONTEND=0
    $<$<BOOL:${MSVC}>:strcasecmp=_stricmp>
    $<$<BOOL:${MSVC}>:strncasecmp=_strnicmp>
)
target_link_libraries(engine_fuse PUBLIC storm_zlib storm_bzip2)

# ------------------------------------------------------------------------------
# 4. Engine: EightyOne (ZX80, ZX81, Jupiter Ace) with isolated symbol prefix
# ------------------------------------------------------------------------------
set(EO_DIR "${THIRDPARTY_DIR}/eightyone")
set(EO_SRC
    "${EO_DIR}/81/kbstatus.cpp"
    "${EO_DIR}/81/ide/ide.cpp"
    "${EO_DIR}/81/Utils.cpp"
    "${EO_DIR}/81/tzx/TZXFILE.cpp"
    "${EO_DIR}/81/tzx/tzxadd.cpp"
    "${EO_DIR}/81/tzx/tzxload.cpp"
    "${EO_DIR}/81/tzx/tzxevent.cpp"
    "${EO_DIR}/81/tzx/tzxEventGeneral.cpp"
    "${EO_DIR}/81/tzx/tzxEventTurbo.cpp"
    "${EO_DIR}/81/tzx/tzxEventMisc.cpp"
    "${EO_DIR}/81/zx81config.c"
    "${EO_DIR}/81/sound/sound.c"
    "${EO_DIR}/81/sp0256.c"
    "${EO_DIR}/81/peripherals/dev8255.c"
    "${EO_DIR}/81/Ace/ace.c"
    "${EO_DIR}/81/zx81/zx81.c"
    "${EO_DIR}/81/zx81/rompatch.c"
    "${EO_DIR}/81/zx81/snap.c"
    "${EO_DIR}/81/z80/z80.c"
    "${EO_DIR}/81/z80/z80_ops.c"
    "${EO_DIR}/src/coreopt.c"
    "${EO_DIR}/src/keybovl.c"
    "${EO_DIR}/src/eo.c"
    "${EO_DIR}/src/kbds/zx81kbd.c"
    "${EO_DIR}/src/gamedb/sha1.c"
    "${EO_DIR}/src/compat.cpp"
)

add_library(engine_eo STATIC ${EO_SRC} src/engines/engine_eo.cpp)
target_include_directories(engine_eo PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}/include"
    "${CMAKE_CURRENT_SOURCE_DIR}/src"
    "${CMAKE_CURRENT_SOURCE_DIR}/src/engines"
    "${EO_DIR}"
    "${EO_DIR}/src"
    "${EO_DIR}/81/Ace"
    "${EO_DIR}/81/ide"
    "${EO_DIR}/81/peripherals"
    "${EO_DIR}/81/sound"
    "${EO_DIR}/81/wavtape"
    "${EO_DIR}/81/zx81"
    "${EO_DIR}/81/z80"
    "${EO_DIR}/81/zxprinter"
    "${EO_DIR}/81/tzx"
    "${EO_DIR}/81"
    "${FUSE_DIR}/deps/libretro-common/include"
    $<$<BOOL:${MSVC}>:${MSVC_COMPAT_DIR}>
)
target_compile_definitions(engine_eo PRIVATE GIT_VERSION="1.0.0")
if(MSVC)
    target_compile_options(engine_eo PRIVATE "/FI${CMAKE_CURRENT_SOURCE_DIR}/src/engines/eo_prefix.h")
else()
    target_compile_options(engine_eo PRIVATE -include "${CMAKE_CURRENT_SOURCE_DIR}/src/engines/eo_prefix.h")
endif()

# ------------------------------------------------------------------------------
# 5. Engine: SimCoupe (MGT SAM Coupe) + fmt + resid + SAASound
# ------------------------------------------------------------------------------
set(SIM_DEPS "${THIRDPARTY_DIR}/simcoupe_deps")
set(SIM_DIR "${THIRDPARTY_DIR}/simcoupe")

add_library(sim_fmt STATIC "${SIM_DEPS}/fmt/src/format.cc" "${SIM_DEPS}/fmt/src/os.cc")
target_include_directories(sim_fmt PUBLIC "${SIM_DEPS}/fmt/include")

file(GLOB SIM_RESID_SRC "${SIM_DEPS}/resid/*.cc")
add_library(sim_resid STATIC ${SIM_RESID_SRC})
target_include_directories(sim_resid PUBLIC "${SIM_DEPS}/resid")
target_compile_definitions(sim_resid PRIVATE VERSION="0.16")

set(EXTERNAL_CLK_HZ 8000000)
set(SAMPLE_RATE_HZ 44100)
set(DEFAULT_OVERSAMPLE 6)
set(DEFAULT_UNBOOSTED_MULTIPLIER 1.0)
set(DEFAULT_BOOST 0)
configure_file("${SIM_DEPS}/SAASound/src/config.h.in" "${CMAKE_CURRENT_BINARY_DIR}/simcoupe_gen/saasound_cmake_config.h")
add_library(sim_saasound STATIC
    "${SIM_DEPS}/SAASound/src/SAAAmp.cpp"
    "${SIM_DEPS}/SAASound/src/SAADevice.cpp"
    "${SIM_DEPS}/SAASound/src/SAAEnv.cpp"
    "${SIM_DEPS}/SAASound/src/SAAFreq.cpp"
    "${SIM_DEPS}/SAASound/src/SAAImpl.cpp"
    "${SIM_DEPS}/SAASound/src/SAANoise.cpp"
    "${SIM_DEPS}/SAASound/src/SAASndC.cpp"
    "${SIM_DEPS}/SAASound/src/SAASound.cpp"
)
target_include_directories(sim_saasound PUBLIC "${SIM_DEPS}/SAASound/include" PRIVATE "${CMAKE_CURRENT_BINARY_DIR}/simcoupe_gen")
target_compile_definitions(sim_saasound PRIVATE HAVE_CONFIG_H=1)

file(GLOB SIM_BASE_CPP "${SIM_DIR}/Base/*.cpp")
list(FILTER SIM_BASE_CPP EXCLUDE REGEX ".*Main\\.cpp$")
# Keep Main.cpp actually, just avoid symbol clash (Main::Init/Exit)
file(GLOB SIM_BASE_CPP "${SIM_DIR}/Base/*.cpp")

add_library(engine_simcoupe STATIC
    ${SIM_BASE_CPP}
    src/engines/simcoupe_headless/simcoupe_headless.cpp
    src/engines/engine_simcoupe.cpp
)
target_include_directories(engine_simcoupe PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}/include"
    "${CMAKE_CURRENT_SOURCE_DIR}/src"
    "${CMAKE_CURRENT_SOURCE_DIR}/src/engines/simcoupe_headless"
    "${SIM_DIR}/Base"
    "${SIM_DEPS}"
    "${SIM_DEPS}/z80"
    "${FUSE_DIR}/src"
    "${FUSE_DIR}/libspectrum"
    $<$<BOOL:${MSVC}>:${MSVC_COMPAT_DIR}>
)
target_compile_definitions(engine_simcoupe PRIVATE HAVE_CONFIG_H=1 HAVE_LIBZ=1 HAVE_LIBBZ2=1)
target_link_libraries(engine_simcoupe PRIVATE sim_fmt sim_resid sim_saasound storm_zlib storm_bzip2)

# ------------------------------------------------------------------------------
# 6. Engine: sQLux (Sinclair QL 68008)
# ------------------------------------------------------------------------------
set(SQLUX_DIR "${THIRDPARTY_DIR}/sqlux")
set(SQLUX_C_SRC
    "${SQLUX_DIR}/Init.c"
    "${SQLUX_DIR}/QDisk.c"
    "${SQLUX_DIR}/QL_basext.c"
    "${SQLUX_DIR}/QL_boot.c"
    "${SQLUX_DIR}/QL_cconv.c"
    "${SQLUX_DIR}/QL_config.c"
    "${SQLUX_DIR}/QL_driver.c"
    "${SQLUX_DIR}/QL_files.c"
    "${SQLUX_DIR}/QL_hardware.c"
    "${SQLUX_DIR}/QL_poll.c"
    "${SQLUX_DIR}/QL_screen.c"
    "${SQLUX_DIR}/QL_serial.c"
    "${SQLUX_DIR}/QL_sound.c"
    "${SQLUX_DIR}/qsound.c"
    "${SQLUX_DIR}/qimsi.c"
    "${SQLUX_DIR}/qimi.c"
    "${SQLUX_DIR}/ice.c"
    "${SQLUX_DIR}/thor.c"
    "${SQLUX_DIR}/mdv.c"
    "${SQLUX_DIR}/mcs48.c"
    "${SQLUX_DIR}/ipc.c"
    "${SQLUX_DIR}/cycles68k.c"
    "${SQLUX_DIR}/zx8301.c"
    "${SQLUX_DIR}/QLtraps.c"
    "${SQLUX_DIR}/QVFS.c"
    "${SQLUX_DIR}/dummies.c"
    "${SQLUX_DIR}/general.c"
    "${SQLUX_DIR}/iexl_general.c"
    "${SQLUX_DIR}/instructions_ao.c"
    "${SQLUX_DIR}/instructions_pz.c"
    "${SQLUX_DIR}/memaccess.c"
    "${SQLUX_DIR}/qmtrap.c"
    "${SQLUX_DIR}/trace.c"
    "${SQLUX_DIR}/unixstuff.c"
    "${SQLUX_DIR}/util.c"
    "${SQLUX_DIR}/uxfile.c"
    "${SQLUX_DIR}/xc68.c"
    "${SQLUX_DIR}/xcodes.c"
    "${SQLUX_DIR}/xqlmouse.c"
    "${SQLUX_DIR}/Xscreen.c"
    "${SQLUX_DIR}/sqlux_bdi.c"
    "${SQLUX_DIR}/mmodes.c"
    "${SQLUX_DIR}/src/emulator_init.c"
    "${SQLUX_DIR}/src/emulator_options.c"
    "${SQLUX_DIR}/src/sqlux_hexdump.c"
    "${SQLUX_DIR}/sds/sds.c"
    "${SQLUX_DIR}/args/src/args.c"
    "${SQLUX_DIR}/inih/ini.c"
)
if(WIN32)
    list(APPEND SQLUX_C_SRC "${SQLUX_DIR}/src/sqlux_windows.c")
endif()

add_library(engine_sqlux STATIC
    ${SQLUX_C_SRC}
    src/engines/sqlux_headless/sqlux_headless.cpp
    src/engines/engine_sqlux.cpp
)
target_include_directories(engine_sqlux PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}/include"
    "${CMAKE_CURRENT_SOURCE_DIR}/src"
    "${CMAKE_CURRENT_SOURCE_DIR}/src/engines/sqlux_headless"
    "${SQLUX_DIR}"
    "${SQLUX_DIR}/include"
    "${SQLUX_DIR}/sds"
    "${SQLUX_DIR}/args/src"
    "${SQLUX_DIR}/inih"
    $<$<BOOL:${MSVC}>:${MSVC_COMPAT_DIR}>
)
target_compile_definitions(engine_sqlux PRIVATE
    USE_IOSZ=1
    MOUSE=1
    QVFS=1
    EVM_SCR=1
    XSCREEN=1
    NO_LOCK=1
    NO_FORK=1
    SH_MEM=1
)
if(MSVC)
    target_compile_options(engine_sqlux PRIVATE "/FI${CMAKE_CURRENT_SOURCE_DIR}/src/engines/sqlux_headless/sqlux_msvc_compat.h")
endif()

# ------------------------------------------------------------------------------
# 7. Oboe (Android only)
# ------------------------------------------------------------------------------
if(ANDROID)
    add_subdirectory(third_party/oboe EXCLUDE_FROM_ALL)
    option(STORM_ENABLE_ADRENOTOOLS "Enable libadrenotools custom Vulkan driver loading on Android" ON)
    if(STORM_ENABLE_ADRENOTOOLS AND CMAKE_ANDROID_ARCH_ABI STREQUAL "arm64-v8a" AND EXISTS "${CMAKE_CURRENT_SOURCE_DIR}/third_party/libadrenotools/CMakeLists.txt")
        add_subdirectory(third_party/libadrenotools EXCLUDE_FROM_ALL)
        set(STORM_HAS_ADRENOTOOLS ON)
    endif()
endif()

# ------------------------------------------------------------------------------
# 8. Unified storm_spectrum_core Shared Library (Next/ATM + STORM-Compiler + All Engines)
# ------------------------------------------------------------------------------
set(STORM_CORE_SRC
    src/storm_spectrum_core.cpp
    src/storm_audio_dsp.cpp
    src/storm_rewind.cpp
    src/storm_patcher.cpp
    src/storm_mem_search.cpp
    src/storm_upscaler.cpp
    src/storm_ra_runtime.cpp
    src/storm_netplay_transport.cpp
    src/roms/storm_embedded_roms.cpp
    src/compiler/storm_compiler.cpp
    src/compiler/storm_jit_x64.cpp
    src/compiler/storm_jit_a64.cpp
    src/engines/engine_next_atm.cpp
)

if(ANDROID)
    list(APPEND STORM_CORE_SRC
        jni/storm_spectrum_jni.cpp
        jni/storm_oboe_audio.cpp
        jni/storm_librashader.cpp
        jni/storm_gles3_renderer.cpp
        jni/storm_vulkan_renderer.cpp
        jni/storm_adpf.cpp
    )
endif()

add_library(storm_spectrum_core SHARED ${STORM_CORE_SRC})
target_include_directories(storm_spectrum_core
    PUBLIC "${CMAKE_CURRENT_SOURCE_DIR}/include"
    PRIVATE
        "${CMAKE_CURRENT_SOURCE_DIR}/src"
        "${FUSE_DIR}/zlib"
        "${FUSE_DIR}/zlib/contrib/minizip"
        "${THIRDPARTY_DIR}/rcheevos/include"
        "${THIRDPARTY_DIR}/librashader"
        $<$<BOOL:${MSVC}>:${MSVC_COMPAT_DIR}>
)
target_compile_definitions(storm_spectrum_core PRIVATE STORM_SPECTRUM_EXPORTS)
target_link_libraries(storm_spectrum_core PRIVATE
    engine_fuse
    engine_eo
    engine_simcoupe
    engine_sqlux
    rcheevos
    storm_zlib
    storm_bzip2
)

if(ANDROID)
    target_compile_definitions(storm_spectrum_core PRIVATE ANDROID=1)
    if(STORM_HAS_ADRENOTOOLS)
        target_link_libraries(storm_spectrum_core PRIVATE adrenotools)
        target_compile_definitions(storm_spectrum_core PRIVATE STORM_HAS_ADRENOTOOLS=1 STORM_ENABLE_ADRENOTOOLS=1)
    endif()
    target_link_libraries(storm_spectrum_core PRIVATE
        oboe
        android
        log
        EGL
        GLESv3
        dl
        jnigraphics
    )
    target_link_options(storm_spectrum_core PRIVATE -Wl,-z,max-page-size=16384)
elseif(WIN32)
    target_link_libraries(storm_spectrum_core PRIVATE ws2_32)
endif()

# ------------------------------------------------------------------------------
# 9. Smoke Test Executable (Windows / Host verification across all 10 systems)
# ------------------------------------------------------------------------------

if(MSVC AND CMAKE_SIZEOF_VOID_P EQUAL 8 AND NOT CMAKE_SYSTEM_PROCESSOR MATCHES "ARM64|aarch64")
    set_source_files_properties("src/storm_upscaler.cpp" "src/storm_audio_dsp.cpp" PROPERTIES COMPILE_OPTIONS "/arch:AVX2")
endif()

if(STORM_SPECTRUM_BUILD_TESTS AND NOT ANDROID)
    add_executable(core_smoke_test tests/core_smoke_test.cpp)
    target_include_directories(core_smoke_test PRIVATE "${CMAKE_CURRENT_SOURCE_DIR}/include" "${CMAKE_CURRENT_SOURCE_DIR}/src")
    target_link_libraries(core_smoke_test PRIVATE storm_spectrum_core)
endif()
