package org.example.citywatch.view.bookmark_updates;

import org.example.citywatch.interface_adapter.bookmark_updates.BookmarkUpdatesController;
import org.example.citywatch.interface_adapter.bookmark_updates.BookmarkUpdatesViewModel;
import org.example.citywatch.interface_adapter.bookmark_updates.BookmarkUpdatesViewModel.Report;
import org.example.citywatch.interface_adapter.bookmark_updates.BookmarkUpdatesViewModel.UpdateItem;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.Scrollable;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Rectangle;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

public class BookmarkUpdatesView extends JPanel {
    static final String PROMPT =
            "Select a bookmark and click Open to see its updates.";
    private static final Color UNREAD_BACKGROUND = new Color(255, 248, 220);
    private static final Color CONTENT_BACKGROUND = Color.WHITE;
    private static final Color DIVIDER = new Color(225, 225, 225);

    private final BookmarkUpdatesController controller;
    private final BookmarkUpdatesViewModel viewModel;

    private final JLabel titleLabel = safeLabel(PROMPT);
    private final JLabel listingLabel = safeLabel(" ");

    //details, summary and updates all live inside this scrollable box
    private final ContentPanel content = new ContentPanel();
    private final JTextArea detailsArea = readOnlyArea();
    private final JLabel summaryLabel = safeLabel(" ");

    private final JButton markReviewedButton = new JButton("Mark as reviewed");
    private final JLabel messageLabel = safeLabel(" ");
    private final JTextArea errorArea = readOnlyArea();

    private boolean busy;

    public BookmarkUpdatesView(final BookmarkUpdatesController controller,
                               final BookmarkUpdatesViewModel viewModel) {
        //same gaps as BookmarksView, so the two boxes line up
        super(new BorderLayout(12, 12));
        this.controller = Objects.requireNonNull(controller);
        this.viewModel = Objects.requireNonNull(viewModel);

        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setPreferredSize(new Dimension(500, 400));

        //bold, but the same size as the list heading on the left
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD));
        listingLabel.setForeground(new Color(160, 90, 0));
        listingLabel.setVisible(false);

        //top: only the title and the listing label
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        for (JComponent part : new JComponent[] {titleLabel, listingLabel}) {
            part.setAlignmentX(Component.LEFT_ALIGNMENT);
            header.add(part);
        }
        add(header, BorderLayout.NORTH);

        //middle: details, summary and update history in one box, level with
        // the bookmark list
        content.setBackground(CONTENT_BACKGROUND);
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        summaryLabel.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        JScrollPane scroll = new JScrollPane(content);
        scroll.getViewport().setBackground(CONTENT_BACKGROUND);
        add(scroll, BorderLayout.CENTER);

        //bottom: button, confirmation message, errors
        errorArea.setForeground(new Color(160, 0, 0));
        errorArea.setRows(2);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttons.add(markReviewedButton);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(messageLabel, BorderLayout.CENTER);
        bottom.add(errorArea, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        //send the newest update on screen, so updates that arrive later stay
        // unread
        markReviewedButton.addActionListener(event ->
                viewModel.getReport().ifPresent(report ->
                        report.newestUpdateId.ifPresent(updateId ->
                                runAsync(() -> controller.markReviewed(
                                        report.source, report.sourceRecordId,
                                        updateId)))));

        viewModel.addPropertyChangeListener(event -> {
            if (BookmarkUpdatesViewModel.UPDATES_PROPERTY.equals(
                    event.getPropertyName())) {
                viewModel.getReport()
                        .ifPresentOrElse(this::render, this::showPrompt);
            }
            errorArea.setText(viewModel.getError());
            updateControls();
        });

        updateControls();
    }

    /**
     * Shows a bookmark's details and update history. Called when the user
     * opens a bookmark.
     */
    public void open(final String source, final String sourceRecordId) {
        runAsync(() -> controller.open(source, sourceRecordId));
    }

    /**
     * Re-opens the bookmark currently shown, e.g. after a refresh. Does
     * nothing if none is open.
     */
    public void reload() {
        viewModel.getReport().ifPresent(
                report -> open(report.source, report.sourceRecordId));
    }

    /**
     * Clears the panel if it is showing this report, e.g. after its bookmark
     * was removed.
     */
    public void close(final String source, final String sourceRecordId) {
        viewModel.getReport()
                .filter(report -> report.source.equals(source)
                        && report.sourceRecordId.equals(sourceRecordId))
                .ifPresent(report -> viewModel.clear());
    }

    //HELPERS

    private void showPrompt() {
        titleLabel.setText(PROMPT);
        showListing("");
        messageLabel.setText(" ");
        content.removeAll();
        content.revalidate();
        content.repaint();
    }

    private void render(final Report report) {
        titleLabel.setText(report.title);
        showListing(report.listingText);
        messageLabel.setText(report.message.isEmpty() ? " " : report.message);

        //rebuild the box: details (if any), the unread summary, then one
        // block per update
        content.removeAll();
        if (!report.detailLines.isEmpty()) {
            detailsArea.setText(String.join("\n", report.detailLines));
            addToContent(detailsArea);
        }
        summaryLabel.setText(report.summaryText);
        addToContent(summaryLabel);
        for (UpdateItem item : report.updates) {
            addToContent(updateArea(item));
        }
        content.revalidate();
        content.repaint();
    }

    private void addToContent(final JComponent part) {
        part.setAlignmentX(Component.LEFT_ALIGNMENT);
        content.add(part);
    }

    /**
     * One update as a heading plus one line per changed field; unread
     * updates are highlighted.
     */
    private static JTextArea updateArea(final UpdateItem item) {
        StringBuilder text = new StringBuilder();
        if (item.unread) {
            text.append("NEW  ");
        }
        text.append(item.kindText).append("  |  ").append(item.observedAtText);
        for (String line : item.changeLines) {
            text.append("\n    ").append(line);
        }

        JTextArea area = readOnlyArea();
        area.setText(text.toString());
        area.setFont(area.getFont()
                .deriveFont(item.unread ? Font.BOLD : Font.PLAIN));
        area.setOpaque(true);
        area.setBackground(
                item.unread ? UNREAD_BACKGROUND : CONTENT_BACKGROUND);
        area.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, DIVIDER),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));
        return area;
    }

    /**
     * Shows the listing label only when it has text, so an empty label takes
     * no space.
     */
    private void showListing(final String text) {
        listingLabel.setText(text);
        listingLabel.setVisible(!text.isEmpty());
    }

    private void updateControls() {
        boolean canReview =
                viewModel.getReport().map(report -> report.hasUnread)
                        .orElse(false);
        markReviewedButton.setEnabled(!busy && canReview);
    }

    /**
     * Runs a controller call off the Swing thread; ignores the call if one
     * is already running.
     */
    private void runAsync(final Runnable action) {
        if (busy) {
            return;
        }
        busy = true;
        updateControls();

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                action.run();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    viewModel.showError("Operation interrupted. Please retry.");
                } catch (ExecutionException exception) {
                    viewModel.showError("Unexpected failure. Please retry: "
                            + exception.getCause().getMessage());
                } finally {
                    busy = false;
                    updateControls();
                }
            }
        }.execute();
    }

    /**
     * A label that never interprets its text as HTML, since report text
     * comes from outside feeds.
     */
    private static JLabel safeLabel(final String text) {
        JLabel label = new JLabel(text);
        label.putClientProperty("html.disable", Boolean.TRUE);
        return label;
    }

    /**
     * A read-only, wrapping text area that is only as tall as its text.
     */
    private static JTextArea readOnlyArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }

    /**
     * A vertical panel that always matches the scroll pane's width, so long
     * text wraps
     * instead of scrolling sideways, while a long history still scrolls up
     * and down.
     */
    private static final class ContentPanel extends JPanel
            implements Scrollable {
        ContentPanel() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(final Rectangle visible,
                                              final int orientation, final int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(final Rectangle visible,
                                               final int orientation, final int direction) {
            return visible.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
