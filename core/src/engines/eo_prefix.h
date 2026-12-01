#ifndef STORM_EO_PREFIX_H
#define STORM_EO_PREFIX_H

/* Isolate EightyOne symbols from Fuse and other engine libraries */
#define z80_init              eo_z80_init
#define z80_reset             eo_z80_reset
#define z80_nmi               eo_z80_nmi
#define z80_interrupt         eo_z80_interrupt
#define z80_do_opcode         eo_z80_do_opcode
#define z80                   eo_z80
#define halted                eo_halted

#define sound_init            eo_sound_init
#define sound_end             eo_sound_end
#define sound_frame           eo_sound_frame
#define sound_beeper          eo_sound_beeper
#define sound_ay_init         eo_sound_ay_init
#define sound_ay_write        eo_sound_ay_write
#define sound_ay_reset        eo_sound_ay_reset
#define sound_lowlevel_init   eo_sound_lowlevel_init
#define sound_lowlevel_end    eo_sound_lowlevel_end
#define sound_lowlevel_frame  eo_sound_lowlevel_frame

#define log_cb                eo_log_cb
#define audio_cb              eo_audio_cb
#define sound_enabled         eo_sound_enabled
#define halfcarry_add_table   eo_halfcarry_add_table
#define halfcarry_sub_table   eo_halfcarry_sub_table
#define overflow_add_table    eo_overflow_add_table
#define overflow_sub_table    eo_overflow_sub_table
#define coreopt               eo_coreopt
#define event_next_event      eo_event_next_event
#define parity_table          eo_parity_table
#define sz53_table            eo_sz53_table
#define sz53p_table           eo_sz53p_table
#define tstates               eo_tstates


#endif
