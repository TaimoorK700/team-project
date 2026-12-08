package org.example.citywatch.view.ttc_disruptions;

import org.example.citywatch.interface_adapter.bookmarks.BookmarksController;
import org.example.citywatch.interface_adapter.bookmarks.BookmarksViewModel;
import org.example.citywatch.interface_adapter.refresh_reports.RefreshReportsController;
import org.example.citywatch.interface_adapter.refresh_reports.RefreshReportsViewModel;
import org.example.citywatch.interface_adapter.refresh_reports.RefreshReportsViewModel.SourceStatus;
import org.example.citywatch.interface_adapter.ttc_disruptions.TtcDisruptionsController;
import org.example.citywatch.interface_adapter.ttc_disruptions.TtcDisruptionsViewModel;
import org.example.citywatch.interface_adapter.ttc_disruptions.TtcDisruptionsViewModel.AlertItem;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.HierarchyEvent;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

/**
 * Screen that shows TTC alerts affecting the user's subscriptions, general
 * advisories,
 * and the details of the selected alert, which the user can bookmark.
 */
public final class TtcDisruptionsView extends JPanel {
    private final TtcDisruptionsController controller;
    private final TtcDisruptionsViewModel viewModel;
    private final RefreshReportsController refreshController;
            // shared refresh (all sources)
    private final RefreshReportsViewModel refreshViewModel;
            // tells us if the last TTC refresh failed
    private final BookmarksController bookmarksController;
            // UC7: saves a bookmark
    private final BookmarksViewModel bookmarksViewModel;
            // UC7: result of the bookmark action

    // Top: last update time, stale warning, refresh button
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel staleLabel = new JLabel(" ");
    private final JButton refreshButton = new JButton("Refresh");

    // Left: alerts for my subscriptions, then general advisories
    private final DefaultListModel<AlertItem> matchModel =
            new DefaultListModel<>();
    private final JList<AlertItem> matchList = new JList<>(matchModel);
    private final JLabel emptyLabel = new JLabel(" ");
    private final DefaultListModel<AlertItem> advisoryModel =
            new DefaultListModel<>();
    private final JList<AlertItem> advisoryList = new JList<>(advisoryModel);
    private final JPanel advisoryPanel = new JPanel(new BorderLayout(0, 4));

    // Right: details of the selected alert
    private final JEditorPane detailArea = new JEditorPane();   // simple HTML
    private final JButton bookmarkButton = new JButton("Bookmark");

    // Bottom: feedback and errors
    private final JLabel messageLabel = new JLabel(" ");
    private final JTextArea errorArea = new JTextArea(2, 40);

    private boolean busy;
            // true while a background action is running, so buttons can't be
            // pressed until it finishes
    private boolean reloadPending;
            // a reload was asked for while busy; run it when the current
    // action ends

    public TtcDisruptionsView(final TtcDisruptionsController controller,
                              final TtcDisruptionsViewModel viewModel,
                              final RefreshReportsController refreshController,
                              final RefreshReportsViewModel refreshViewModel,
                              final BookmarksController bookmarksController,
                              final BookmarksViewModel bookmarksViewModel) {
        super(new BorderLayout(12, 12));
        this.controller = Objects.requireNonNull(controller);
        this.viewModel = Objects.requireNonNull(viewModel);
        this.refreshController = Objects.requireNonNull(refreshController);
        this.refreshViewModel = Objects.requireNonNull(refreshViewModel);
        this.bookmarksController = Objects.requireNonNull(bookmarksController);
        this.bookmarksViewModel = Objects.requireNonNull(bookmarksViewModel);

        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setPreferredSize(new Dimension(900, 500));

        // Top row
        staleLabel.setForeground(new Color(170, 90, 0));
        JPanel statusText = new JPanel(new GridLayout(2, 1));
        statusText.add(statusLabel);
        statusText.add(staleLabel);
        JPanel top = new JPanel(new BorderLayout(12, 0));
        top.add(statusText, BorderLayout.CENTER);
        top.add(refreshButton, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        // Left column: two lists, so advisories are clearly separate from
        // matched alerts
        matchList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        advisoryList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel matchPanel = new JPanel(new BorderLayout(0, 4));
        matchPanel.add(new JLabel("Alerts for your routes and stations"),
                BorderLayout.NORTH);
        matchPanel.add(new JScrollPane(matchList), BorderLayout.CENTER);
        matchPanel.add(emptyLabel, BorderLayout.SOUTH);

        advisoryList.setVisibleRowCount(4);
        advisoryPanel.add(new JLabel("General advisories (all TTC riders)"),
                BorderLayout.NORTH);
        advisoryPanel.add(new JScrollPane(advisoryList), BorderLayout.CENTER);

        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.add(matchPanel, BorderLayout.CENTER);
        left.add(advisoryPanel, BorderLayout.SOUTH);
        advisoryPanel.setVisible(false);

        // Right column: details + bookmark
        detailArea.setEditable(false);
        detailArea.setContentType("text/html");
        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.add(new JLabel("Details"), BorderLayout.NORTH);
        right.add(new JScrollPane(detailArea), BorderLayout.CENTER);
        right.add(bookmarkButton, BorderLayout.SOUTH);

        JPanel columns = new JPanel(new GridLayout(1, 2, 12, 0));
        columns.add(left);
        columns.add(right);
        add(columns, BorderLayout.CENTER);

        // Bottom: message + error
        errorArea.setEditable(false);
        errorArea.setFocusable(false);
        errorArea.setOpaque(false);
        errorArea.setLineWrap(true);
        errorArea.setWrapStyleWord(true);
        errorArea.setForeground(new Color(160, 0, 0));
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(messageLabel, BorderLayout.NORTH);
        bottom.add(errorArea, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        // Selecting in one list clears the other, so only one alert is
        // "open" at a time
        matchList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()
                    && matchList.getSelectedValue() != null) {
                advisoryList.clearSelection();
            }
            showDetail();
        });
        advisoryList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()
                    && advisoryList.getSelectedValue() != null) {
                matchList.clearSelection();
            }
            showDetail();
        });

        // Refresh fetches every source in the background; we reload when it
        // finishes (listener below)
        refreshButton.addActionListener(event -> {
            if (refreshController.refresh()) {
                messageLabel.setText("Refreshing...");
            }
        });

        // Bookmark the selected alert through UC7, so it shows in the
        // Bookmarks tab
        bookmarkButton.addActionListener(event -> selected().ifPresent(item ->
                runAsync(() -> bookmarksController.add("TTC", item.alertId))));

        // Redraw when our view model changes
        viewModel.addPropertyChangeListener(event -> {
            if (TtcDisruptionsViewModel.DISRUPTIONS_PROPERTY.equals(
                    event.getPropertyName())) {
                fill(matchModel, viewModel.getMatches());
                fill(advisoryModel, viewModel.getAdvisories());
                advisoryPanel.setVisible(!viewModel.getAdvisories().isEmpty());

                statusLabel.setText(textOrSpace(viewModel.getStatusText()));
                emptyLabel.setText(textOrSpace(viewModel.getEmptyText()));
                showDetail();
            }
            errorArea.setText(viewModel.getError());
            updateControls();
        });

        // After any refresh: show whether TTC failed (stale data), then
        // reload the alerts
        refreshViewModel.addPropertyChangeListener(event -> {
            showStaleWarning();
            messageLabel.setText(" ");
            loadDisruptions();
        });

        // Show the result of the bookmark action
        bookmarksViewModel.addPropertyChangeListener(event -> {
            if (BookmarksViewModel.BOOKMARKS_PROPERTY.equals(
                    event.getPropertyName())) {
                messageLabel.setText(
                        textOrSpace(bookmarksViewModel.getMessage()));
            } else {
                errorArea.setText(bookmarksViewModel.getError());
            }
        });

        // Both bookmark screens share one view model, so clear any message
        // left over from the other tab when this tab is shown.
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0
                    && isShowing()) {
                messageLabel.setText(" ");
            }
        });

        updateControls();
    }

    /**
     * Asks for the latest saved alerts. Called at start, after a refresh,
     * and after subscriptions change.
     */
    public void loadDisruptions() {
        if (busy) {
            reloadPending =
                    true;   // don't lose a reload (e.g. a refresh finished
            // during a bookmark)
            return;
        }
        runAsync(controller::load);
    }

    /**
     * If the last refresh failed for TTC, say that the list is older data
     * (the refresh line has the time).
     */
    private void showStaleWarning() {
        Optional<SourceStatus> status = refreshViewModel.getStatus("TTC");
        if (status.isPresent() && !status.get().refreshed) {
            staleLabel.setText(status.get().statusText);
        } else {
            staleLabel.setText(" ");
        }
    }

    /**
     * Shows every detail of the selected alert, or a hint when nothing is
     * selected.
     */
    private void showDetail() {
        Optional<AlertItem> item = selected();
        if (item.isEmpty()) {
            detailArea.setText(html("Select an alert to see its details."));
        } else {
            AlertItem alert = item.get();
            StringBuilder text = new StringBuilder();
            text.append("<b>").append(html(alert.title)).append("</b><br><br>");
            if (!alert.affectedText.isEmpty()) {
                String names = alert.affectedText.replaceFirst("^Affects: ", "");
                text.append("<b>Affects</b>: ").append(html(names)).append("<br><br>");
            }
            text.append("<b>When</b>: ").append(alert.timeText)
                    .append("<br><br>");
            if (!alert.description.isEmpty()) {
                text.append(html(alert.description)).append("<br><br>");
            }
            text.append("<b>Source</b>: TTC");
            if (!alert.sourceUrl.isEmpty()) {
                text.append(" (").append(alert.sourceUrl).append(")");
            }
            detailArea.setText(
                    "<html><body style='font-family: sans-serif; font-size: "
                            + "11pt'>"
                            + text + "</body></html>");
            detailArea.setCaretPosition(0);
        }
        updateControls();
    }

    private static String html(final String text) {
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\n", "<br>");
    }

    /**
     * The alert selected in either list.
     */
    private Optional<AlertItem> selected() {
        if (matchList.getSelectedValue() != null) {
            return Optional.of(matchList.getSelectedValue());
        }
        return Optional.ofNullable(advisoryList.getSelectedValue());
    }

    /**
     * Replaces a list's items with the new ones.
     */
    private static void fill(final DefaultListModel<AlertItem> model,
                             final List<AlertItem> items) {
        model.clear();
        for (AlertItem item : items) {
            model.addElement(item);
        }
    }

    /**
     * JLabel collapses when empty, so keep a space to hold its height.
     */
    private static String textOrSpace(final String text) {
        return text.isEmpty() ? " " : text;
    }

    /**
     * Bookmark only works when an alert is selected and nothing else is
     * running.
     */
    private void updateControls() {
        bookmarkButton.setEnabled(!busy && selected().isPresent());
    }

    /**
     * Runs the action off the Swing thread so the window doesn't freeze
     * while files are read or saved.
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
                    if (reloadPending) {
                        reloadPending = false;
                        loadDisruptions();
                    }
                }
            }
        }.execute();
    }
}
