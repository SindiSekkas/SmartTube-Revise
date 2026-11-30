package com.liskovsoft.smartyoutubetv2.tv.you.player;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class PlayerQualityLabelTest {
    @Test
    public void labelsVideoTracks() {
        assertEquals("2160p60", PlayerQualityLabel.from("4K/60/VP9/HDR"));
        assertEquals("1440p", PlayerQualityLabel.from("2K/30/AV1"));
        assertEquals("1080p", PlayerQualityLabel.from("1080/30/AVC"));
        assertEquals("720p", PlayerQualityLabel.from("720/AVC/2.0"));
    }

    @Test
    public void ignoresInfoWithoutVideo() {
        assertNull(PlayerQualityLabel.from(""));
        assertNull(PlayerQualityLabel.from(null));
        assertNull(PlayerQualityLabel.from("5.1/DRC"));
    }
}
