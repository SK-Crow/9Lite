/*
 * 9Lite stable list panel (not RuneLite code).
 */
package net.runelite.client.ui;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * A list panel whose refresh does not remove and re-add the same rows.
 *
 * Panels call {@link #beginRefresh()}, add the rows for the new state and call
 * {@link #endRefresh()}. When the new rows have the same shape as the rows on
 * screen, only their label text and colours are copied, so Swing keeps the
 * existing components and no empty or shifted frame is painted. A changed row
 * count or row shape falls back to replacing the rows.
 */
public final class StableListPanel extends JPanel {
	private List<Component> pending;
	private boolean refreshing;

	/** Starts collecting rows for one refresh without touching the visible rows. */
	public void beginRefresh() {
		pending = new ArrayList<>();
		refreshing = true;
	}

	@Override
	public Component add(Component component) {
		if (refreshing) {
			pending.add(component);
			return component;
		}
		return super.add(component);
	}

	@Override
	public void removeAll() {
		if (refreshing) {
			pending.clear();
			return;
		}
		super.removeAll();
	}

	/** Applies the collected rows and repaints the panel. */
	public void endRefresh() {
		if (!refreshing) {
			return;
		}
		refreshing = false;
		final List<Component> fresh = pending;
		pending = null;
		if (sameShape(this, fresh)) {
			for (int i = 0; i < getComponentCount(); i++) {
				copyInto(getComponent(i), fresh.get(i));
			}
		} else {
			super.removeAll();
			for (Component component : fresh) {
				super.add(component);
			}
		}
		revalidate();
		repaint();
	}

	private static boolean sameShape(Container current, List<Component> fresh) {
		if (current.getComponentCount() != fresh.size()) {
			return false;
		}
		for (int i = 0; i < fresh.size(); i++) {
			if (!sameShape(current.getComponent(i), fresh.get(i))) {
				return false;
			}
		}
		return true;
	}

	private static boolean sameShape(Component current, Component fresh) {
		if (current.getClass() != fresh.getClass()) {
			return false;
		}
		if (current instanceof Container) {
			final Container currentContainer = (Container) current;
			final Container freshContainer = (Container) fresh;
			if (currentContainer.getComponentCount() != freshContainer.getComponentCount()) {
				return false;
			}
			for (int i = 0; i < currentContainer.getComponentCount(); i++) {
				if (!sameShape(currentContainer.getComponent(i), freshContainer.getComponent(i))) {
					return false;
				}
			}
		}
		return true;
	}

	private static void copyInto(Component current, Component fresh) {
		if (current.getClass() != fresh.getClass()) {
			return;
		}
		if (current instanceof JLabel && fresh instanceof JLabel) {
			final JLabel currentLabel = (JLabel) current;
			final JLabel freshLabel = (JLabel) fresh;
			if (!currentLabel.getText().equals(freshLabel.getText())) {
				currentLabel.setText(freshLabel.getText());
			}
			if (!currentLabel.getForeground().equals(freshLabel.getForeground())) {
				currentLabel.setForeground(freshLabel.getForeground());
			}
		}
		if (current instanceof Container && fresh instanceof Container) {
			final Container currentContainer = (Container) current;
			final Container freshContainer = (Container) fresh;
			for (int i = 0; i < currentContainer.getComponentCount(); i++) {
				copyInto(currentContainer.getComponent(i), freshContainer.getComponent(i));
			}
		}
	}
}
