package com.example.ltud.feature.profile;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ProfileAvatarStorageTest {

    @Test
    public void calculateInSampleSize_smallOrInvalidDimensions_returnsOne() {
        assertEquals(1, ProfileAvatarStorage.calculateInSampleSize(0, 0));
        assertEquals(1, ProfileAvatarStorage.calculateInSampleSize(-100, 200));
        assertEquals(1, ProfileAvatarStorage.calculateInSampleSize(200, -100));
        assertEquals(1, ProfileAvatarStorage.calculateInSampleSize(512, 512));
    }

    @Test
    public void calculateInSampleSize_largeDimensions_scalesPowerOfTwo() {
        assertEquals(2, ProfileAvatarStorage.calculateInSampleSize(513, 512));
        assertEquals(2, ProfileAvatarStorage.calculateInSampleSize(1024, 768));
        assertEquals(2, ProfileAvatarStorage.calculateInSampleSize(1025, 512));
        assertEquals(4, ProfileAvatarStorage.calculateInSampleSize(1026, 512));
        assertEquals(4, ProfileAvatarStorage.calculateInSampleSize(2048, 256));
        assertEquals(4, ProfileAvatarStorage.calculateInSampleSize(2048, 2048));
    }
}
