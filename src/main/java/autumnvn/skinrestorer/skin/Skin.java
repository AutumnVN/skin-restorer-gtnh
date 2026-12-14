package autumnvn.skinrestorer.skin;

public class Skin {

    public final String name;
    public final String hash;
    public final boolean slim;
    public final byte[] png;

    public Skin(String name, String hash, boolean slim, byte[] png) {
        this.name = name;
        this.hash = hash;
        this.slim = slim;
        this.png = png;
    }
}
