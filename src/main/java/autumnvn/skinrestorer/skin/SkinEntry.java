package autumnvn.skinrestorer.skin;

import java.util.Locale;

public class SkinEntry {

    public static final String MOJANG = "mojang";
    public static final String WEB = "web";

    public static final String AUTO = "auto";
    public static final String SLIM = "slim";
    public static final String CLASSIC = "classic";

    public String source;
    public String variant = AUTO;
    public String hash;
    public Boolean slim;
    public transient boolean manual;

    public SkinEntry() {
    }

    public SkinEntry(String source, String variant) {
        this.source = source;
        this.variant = variant;
    }

    public String type() {
        int index = source == null ? -1 : source.indexOf(':');
        return index < 0 ? "" : source.substring(0, index)
            .toLowerCase(Locale.ROOT);
    }

    public String value() {
        int index = source == null ? -1 : source.indexOf(':');
        return index < 0 ? "" : source.substring(index + 1);
    }

    public boolean isSlim() {
        if (SLIM.equalsIgnoreCase(variant)) {
            return true;
        }
        if (CLASSIC.equalsIgnoreCase(variant)) {
            return false;
        }
        return Boolean.TRUE.equals(slim);
    }

    public boolean isAuto() {
        return variant == null || AUTO.equalsIgnoreCase(variant);
    }
}
