package com.areanotes;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.PluginPanel;

/** Sidebar panel for creating areas and managing their notes. */
class AreaNotesPanel extends PluginPanel {
    private static final ImageIcon PENCIL_ICON = createPencilIcon();
    private static final Dimension ICON_BUTTON_SIZE = new Dimension(22, 22);

    private final AreaNotesPlugin plugin;
    private final JPanel currentAreasBox = new JPanel();
    private final JLabel statusLabel = new JLabel(" ");
    private final JTextField newAreaField = new JTextField();
    private final JPanel areaList = new JPanel();

    AreaNotesPanel(AreaNotesPlugin plugin) {
        super(false);
        this.plugin = plugin;

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(ColorScheme.DARK_GRAY_COLOR);

        JLabel title = new JLabel("Area Notes");
        title.setForeground(ColorScheme.BRAND_ORANGE);
        content.add(left(title));

        currentAreasBox.setLayout(new BoxLayout(currentAreasBox, BoxLayout.Y_AXIS));
        currentAreasBox.setBackground(ColorScheme.DARK_GRAY_COLOR);
        content.add(left(currentAreasBox));
        content.add(Box.createVerticalStrut(8));

        newAreaField.setToolTipText("Name for a new area around your current position");
        newAreaField.addActionListener(e -> createArea());
        JButton createButton = new JButton("Create area here");
        createButton.addActionListener(e -> createArea());

        JPanel createRow = new JPanel(new BorderLayout(4, 0));
        createRow.setBackground(ColorScheme.DARK_GRAY_COLOR);
        createRow.add(newAreaField, BorderLayout.CENTER);
        createRow.add(createButton, BorderLayout.EAST);
        content.add(left(createRow));
        content.add(left(statusLabel));
        content.add(Box.createVerticalStrut(8));

        areaList.setLayout(new BoxLayout(areaList, BoxLayout.Y_AXIS));
        areaList.setBackground(ColorScheme.DARK_GRAY_COLOR);
        content.add(left(areaList));

        setLayout(new BorderLayout());
        add(content, BorderLayout.NORTH);
    }

    /** Rebuilds the panel from the plugin's current state. Must run on the Swing thread. */
    void refresh() {
        currentAreasBox.removeAll();
        List<Area> current = plugin.getCurrentAreas();
        if (current.isEmpty()) {
            currentAreasBox.add(left(plainLabel("Not inside a saved area")));
        } else {
            currentAreasBox.add(left(plainLabel("Current areas:")));
            for (Area area : current) {
                currentAreasBox.add(left(plainLabel("  - " + area.getName())));
            }
        }

        areaList.removeAll();
        List<Area> areas = plugin.getAreas();
        if (areas.isEmpty()) {
            areaList.add(left(plainLabel("No areas yet. Stand somewhere and create one above.")));
        }
        for (Area area : areas) {
            areaList.add(left(buildAreaSection(area)));
            areaList.add(Box.createVerticalStrut(6));
        }

        currentAreasBox.revalidate();
        areaList.revalidate();
        revalidate();
        repaint();
    }

    private void createArea() {
        String name = newAreaField.getText().trim();
        if (name.isEmpty()) {
            statusLabel.setText("Type a name for the area first.");
            return;
        }
        if (!plugin.createArea(name)) {
            statusLabel.setText("Log in to create an area.");
            return;
        }
        newAreaField.setText("");
        statusLabel.setText("Created \"" + name + "\".");
    }

    private JPanel buildAreaSection(Area area) {
        JPanel section = new JPanel();
        section.setLayout(new BoxLayout(section, BoxLayout.Y_AXIS));
        section.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        section.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        JPanel header = new JPanel(new BorderLayout(4, 0));
        header.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        JLabel name = new JLabel(area.getName() + " (r=" + area.getRadius() + ")");
        name.setForeground(ColorScheme.BRAND_ORANGE);

        JPanel headerButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        headerButtons.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        JButton editArea = compactIconButton(PENCIL_ICON, "Edit area name and radius");
        editArea.addActionListener(e -> editAreaDialog(area));
        JButton deleteArea = compactTextButton("X", "Delete area");
        deleteArea.addActionListener(e -> confirmDeleteArea(area));
        headerButtons.add(editArea);
        headerButtons.add(deleteArea);

        header.add(name, BorderLayout.CENTER);
        header.add(headerButtons, BorderLayout.EAST);
        section.add(left(header));
        section.add(Box.createVerticalStrut(4));

        for (Note note : area.getNotesSnapshot()) {
            section.add(left(buildNoteRow(area, note)));
        }

        JTextField noteField = new JTextField();
        noteField.setToolTipText("New reminder for this area");
        JButton addButton = new JButton("Add");
        Runnable addNote = () -> plugin.addNote(area.getId(), noteField.getText());
        noteField.addActionListener(e -> addNote.run());
        addButton.addActionListener(e -> addNote.run());

        JPanel addRow = new JPanel(new BorderLayout(4, 0));
        addRow.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        addRow.add(noteField, BorderLayout.CENTER);
        addRow.add(addButton, BorderLayout.EAST);
        section.add(Box.createVerticalStrut(4));
        section.add(left(addRow));

        return section;
    }

    private JPanel buildNoteRow(Area area, Note note) {
        JPanel row = new JPanel(new BorderLayout(4, 0));
        row.setBackground(ColorScheme.DARKER_GRAY_COLOR);

        // The checkbox ticks the note off for this session. The overlay updates on its own.
        JCheckBox checkBox = new JCheckBox(note.getText(), plugin.isChecked(note.getId()));
        checkBox.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        checkBox.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        checkBox.addActionListener(e -> plugin.toggleChecked(note.getId()));

        JPanel noteButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        noteButtons.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        JButton editNote = compactIconButton(PENCIL_ICON, "Edit note text");
        editNote.addActionListener(e -> beginInlineEdit(row, checkBox, area, note));
        JButton deleteNote = compactTextButton("X", "Delete note");
        deleteNote.addActionListener(e -> plugin.deleteNote(area.getId(), note.getId()));
        noteButtons.add(editNote);
        noteButtons.add(deleteNote);

        row.add(checkBox, BorderLayout.CENTER);
        row.add(noteButtons, BorderLayout.EAST);
        return row;
    }

    private void editAreaDialog(Area area) {
        JTextField nameField = new JTextField(area.getName(), 16);
        JSpinner radiusSpinner = new JSpinner(new SpinnerNumberModel(area.getRadius(), 1, 50, 1));

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Name:"));
        form.add(nameField);
        form.add(new JLabel("Radius (tiles):"));
        form.add(radiusSpinner);

        int choice = JOptionPane.showConfirmDialog(
            this,
            form,
            "Edit area",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE);
        if (choice == JOptionPane.OK_OPTION) {
            plugin.updateArea(area.getId(), nameField.getText(), (Integer) radiusSpinner.getValue());
        }
    }

    /** Swaps the note's checkbox for a text field. Enter saves, Escape cancels, clicking away saves. */
    private void beginInlineEdit(JPanel row, JCheckBox checkBox, Area area, Note note) {
        JTextField field = new JTextField(note.getText());
        field.setToolTipText("Enter to save, Esc to cancel");
        boolean[] finished = {false};

        Runnable restore = () -> {
            row.remove(field);
            row.add(checkBox, BorderLayout.CENTER);
            row.revalidate();
            row.repaint();
        };
        Runnable save = () -> {
            if (finished[0]) {
                return;
            }
            finished[0] = true;
            String text = field.getText().trim();
            if (text.isEmpty() || text.equals(note.getText())) {
                restore.run();
            } else {
                // Saving refreshes the panel, which rebuilds this row with the new text.
                plugin.editNote(area.getId(), note.getId(), text);
            }
        };
        Runnable cancel = () -> {
            if (finished[0]) {
                return;
            }
            finished[0] = true;
            restore.run();
        };

        field.addActionListener(e -> save.run());
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                save.run();
            }
        });
        field.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancelEdit");
        field.getActionMap().put("cancelEdit", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cancel.run();
            }
        });

        row.remove(checkBox);
        row.add(field, BorderLayout.CENTER);
        row.revalidate();
        row.repaint();
        field.requestFocusInWindow();
        field.selectAll();
    }

    private void confirmDeleteArea(Area area) {
        int choice = JOptionPane.showConfirmDialog(
            this,
            "Delete area \"" + area.getName() + "\" and all of its notes?",
            "Delete area",
            JOptionPane.OK_CANCEL_OPTION);
        if (choice == JOptionPane.OK_OPTION) {
            plugin.deleteArea(area.getId());
        }
    }

    private static JButton compactIconButton(ImageIcon icon, String tooltip) {
        JButton button = new JButton(icon);
        button.setToolTipText(tooltip);
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setPreferredSize(ICON_BUTTON_SIZE);
        button.setFocusPainted(false);
        return button;
    }

    private static JButton compactTextButton(String text, String tooltip) {
        JButton button = new JButton(text);
        button.setToolTipText(tooltip);
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setPreferredSize(ICON_BUTTON_SIZE);
        button.setFocusPainted(false);
        return button;
    }

    private static ImageIcon createPencilIcon() {
        BufferedImage img = new BufferedImage(12, 12, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(ColorScheme.LIGHT_GRAY_COLOR);
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        // Diagonal pencil shaft
        g.drawLine(3, 9, 9, 3);
        // Tip
        g.fillPolygon(new int[]{2, 4, 2}, new int[]{10, 10, 8}, 3);
        // Eraser cap
        g.setColor(ColorScheme.BRAND_ORANGE);
        g.drawLine(9, 2, 10, 3);
        g.dispose();
        return new ImageIcon(img);
    }

    private static JLabel plainLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
        return label;
    }

    /** Left-aligns a component inside a vertical BoxLayout. Do not cap its size; that hides content added later. */
    private static <T extends JComponent> T left(T component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }
}
