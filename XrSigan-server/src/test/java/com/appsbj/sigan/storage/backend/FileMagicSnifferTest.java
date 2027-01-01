package com.appsbj.sigan.storage.backend;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class FileMagicSnifferTest {

    @Test
    void detectsPngAndFallsBackWhenClientLies() {
        byte[] png = new byte[] {(byte) 0x89, 0x50, 0x4e, 0x47, 0, 0, 0, 0};
        assertEquals("image/png", FileMagicSniffer.sniff(png));
        assertEquals("application/octet-stream", FileMagicSniffer.resolveStoredType(null, "image/png"));
        assertNull(FileMagicSniffer.sniff(new byte[] {1, 2, 3}));
    }
}
