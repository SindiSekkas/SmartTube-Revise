package com.liskovsoft.smartyoutubetv2.tv.you.player;

/**
 * Text of the quality button, Player.dc.html: "2160p", or "1080p60" for high frame rates.
 * Made from the player's quality info, which looks like "4K/60/VP9/HDR" or "1080/30/AVC".
 */
public final class PlayerQualityLabel {
    private PlayerQualityLabel() {
    }

    /** @return the label or null when the info names no video track */
    public static String from(String qualityInfo) {
        if (qualityInfo == null || qualityInfo.isEmpty()) {
            return null;
        }

        String[] parts = qualityInfo.split("/");
        String height = height(parts[0]);
        if (height == null) {
            return null;
        }

        int fps = parts.length > 1 && isNumber(parts[1]) ? Integer.parseInt(parts[1]) : 0;
        return height + "p" + (fps > 30 ? String.valueOf(fps) : "");
    }

    private static String height(String resolution) {
        switch (resolution) {
            case "2K":
                return "1440";
            case "4K":
                return "2160";
            case "8K":
                return "4320";
            default:
                return isNumber(resolution) ? resolution : null;
        }
    }

    private static boolean isNumber(String text) {
        if (text.isEmpty()) {
            return false;
        }
        for (int i = 0; i < text.length(); i++) {
            if (!Character.isDigit(text.charAt(i))) {
                return false;
            }
        }
        return true;
    }
}
