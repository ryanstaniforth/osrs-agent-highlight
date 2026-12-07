package com.agenthighlight;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Insets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.annotation.Nullable;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/**
 * Sidebar panel listing the current highlights, with buttons to remove them.
 * Removing edits the file; the panel then refreshes from the file like any other change.
 */
public class AgentHighlightPanel extends PluginPanel
{
	public interface Actions
	{
		void removeEntry(HighlightEntry entry);

		void clearCategory(Category category);

		void removePath();

		void clearAll();
	}

	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

	private final Actions actions;
	private final JPanel content = new JPanel();

	AgentHighlightPanel(Actions actions)
	{
		this.actions = actions;
		setLayout(new BorderLayout());
		setBorder(new EmptyBorder(8, 8, 8, 8));
		content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
		add(content, BorderLayout.NORTH);
		update(HighlightState.EMPTY, null, false, null);
	}

	/**
	 * Redraws the panel. Must be called on the Swing thread.
	 */
	void update(HighlightState state, @Nullable String error, boolean fileExists, @Nullable LocalTime readAt)
	{
		content.removeAll();

		JLabel title = new JLabel("Agent Highlight");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		content.add(left(title));
		content.add(Box.createVerticalStrut(4));

		String status;
		if (!fileExists)
		{
			status = "No highlights file yet. Your agent writes it to plugin-data/agent-highlight/highlights.json in your .runelite folder. See AGENTS.md there.";
		}
		else if (readAt != null)
		{
			status = "File read at " + TIME.format(readAt);
		}
		else
		{
			status = "Reading file…";
		}
		content.add(left(wrapped(status, ColorScheme.LIGHT_GRAY_COLOR)));

		if (error != null)
		{
			content.add(Box.createVerticalStrut(4));
			content.add(left(wrapped("Could not read the file, still showing the last good version: " + error, ColorScheme.PROGRESS_ERROR_COLOR)));
		}
		for (String warning : state.getWarnings())
		{
			content.add(Box.createVerticalStrut(4));
			content.add(left(wrapped("Skipped " + warning, ColorScheme.PROGRESS_INPROGRESS_COLOR)));
		}

		if (state.isEmpty())
		{
			content.add(Box.createVerticalStrut(8));
			content.add(left(wrapped("Nothing highlighted.", ColorScheme.LIGHT_GRAY_COLOR)));
		}
		else
		{
			content.add(Box.createVerticalStrut(8));
			JButton clearAll = button("Clear all", "Remove every highlight and the route");
			clearAll.addActionListener(e -> actions.clearAll());
			content.add(left(clearAll));
		}

		PathSpec path = state.getPath();
		if (path != null)
		{
			content.add(header("Route", null));
			String text = path.getTarget() == null
				? "Clear route (" + path.getId() + ")"
				: "To " + describe(path.getTarget()) + " (" + path.getId() + ")";
			content.add(row(text, "Remove the route and clear it in Shortest Path", actions::removePath));
		}

		for (Category category : Category.values())
		{
			List<HighlightEntry> entries = state.get(category);
			if (entries.isEmpty())
			{
				continue;
			}
			content.add(header(category.getDisplayName() + " (" + entries.size() + ")", category));
			for (HighlightEntry entry : entries)
			{
				content.add(row(entry.describe(), "Remove this highlight", () -> actions.removeEntry(entry)));
			}
		}

		content.revalidate();
		content.repaint();
	}

	private JComponent header(String text, @Nullable Category category)
	{
		JPanel panel = new JPanel(new BorderLayout());
		panel.setBorder(new EmptyBorder(10, 0, 2, 0));
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeBoldFont());
		label.setForeground(Color.WHITE);
		panel.add(label, BorderLayout.CENTER);
		if (category != null)
		{
			JButton clear = button("Clear", "Remove all " + category.getDisplayName().toLowerCase());
			clear.addActionListener(e -> actions.clearCategory(category));
			panel.add(clear, BorderLayout.EAST);
		}
		return left(panel);
	}

	private JComponent row(String text, String tooltip, Runnable onRemove)
	{
		JPanel panel = new JPanel(new BorderLayout(4, 0));
		panel.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		panel.setBorder(BorderFactory.createCompoundBorder(
			BorderFactory.createMatteBorder(0, 0, 1, 0, ColorScheme.DARK_GRAY_COLOR),
			new EmptyBorder(4, 6, 4, 4)));
		panel.add(wrapped(text, ColorScheme.TEXT_COLOR), BorderLayout.CENTER);
		JButton remove = button("×", tooltip);
		remove.addActionListener(e -> onRemove.run());
		panel.add(remove, BorderLayout.EAST);
		return left(panel);
	}

	private static JButton button(String text, String tooltip)
	{
		JButton button = new JButton(text);
		button.setToolTipText(tooltip);
		button.setFocusPainted(false);
		button.setMargin(new Insets(1, 6, 1, 6));
		return button;
	}

	private static JLabel wrapped(String text, Color color)
	{
		String html = "<html><body style='width: 150px'>" + escape(text) + "</body></html>";
		JLabel label = new JLabel(html);
		label.setForeground(color);
		label.setFont(FontManager.getRunescapeSmallFont());
		return label;
	}

	private static <T extends JComponent> T left(T component)
	{
		component.setAlignmentX(LEFT_ALIGNMENT);
		component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
		return component;
	}

	private static String describe(WorldPoint p)
	{
		return p.getX() + ", " + p.getY() + ", " + p.getPlane();
	}

	private static String escape(String s)
	{
		return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}
}
