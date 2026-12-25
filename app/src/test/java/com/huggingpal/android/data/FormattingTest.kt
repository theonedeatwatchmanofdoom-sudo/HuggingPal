package com.huggingpal.android.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattingTest {
    @Test fun formatsBytes() {
        assertEquals("1.0 KB", formatBytes(1024))
        assertEquals("1.0 GB", formatBytes(1024L * 1024L * 1024L))
        assertEquals("Size unavailable", formatBytes(0))
        assertEquals("0 B", formatStorageBytes(0))
        assertEquals("512.0 MB", formatStorageBytes(512L * 1024L * 1024L))
    }
}
