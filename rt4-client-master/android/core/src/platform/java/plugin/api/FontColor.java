package plugin.api;

/** Android copy: no java.awt.Color dependency. */
public class FontColor {
	public static final FontColor YELLOW = new FontColor(16776960);
	public final int colorCode;

	public FontColor(int colorCode) {
		this.colorCode = colorCode;
	}
}
