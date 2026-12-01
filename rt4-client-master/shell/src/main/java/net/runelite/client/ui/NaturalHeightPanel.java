/*
 * 9Lite natural-height column (not RuneLite code).
 *
 * Holds a column of rows at its own preferred height, pinned to the top, even
 * when the container it is put in is taller. RuneLite's panels never stretch
 * vertically, because they sit in a scroll pane that gives them their
 * preferred height; the 9Lite sidebar instead hands a page the whole viewport,
 * and a DynamicGridLayout then spreads its rows over that height, which put two
 * config options hundreds of pixels apart.
 */
package net.runelite.client.ui;

import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import javax.swing.JPanel;

public final class NaturalHeightPanel extends JPanel {
	public NaturalHeightPanel(JPanel rows) {
		super(new GridBagLayout());
		setBackground(rows.getBackground());

		// Weight across but not down, so the rows keep the height they ask for.
		GridBagConstraints constraints = new GridBagConstraints();
		constraints.gridx = 0;
		constraints.gridy = 0;
		constraints.weightx = 1;
		constraints.weighty = 0;
		constraints.fill = GridBagConstraints.HORIZONTAL;
		constraints.anchor = GridBagConstraints.NORTH;
		add(rows, constraints);

		// GridBagLayout centres a grid that has no weight to absorb the spare
		// height, so an empty row takes that space instead and the rows stay at
		// the top, where RuneLite puts them.
		JPanel filler = new JPanel();
		filler.setOpaque(false);
		constraints.gridy = 1;
		constraints.weighty = 1;
		constraints.fill = GridBagConstraints.BOTH;
		add(filler, constraints);
	}
}
