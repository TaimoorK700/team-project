package org.example.citywatch.view.road_restriction_details;

import org.example.citywatch.interface_adapter.road_restriction_details.RoadRestrictionDetailsController;
import org.example.citywatch.interface_adapter.road_restriction_details.RoadRestrictionDetailsViewModel;
import org.example.citywatch.use_case.road_dashboard.NearbyRoadRestrictionMatch;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;

import org.example.citywatch.interface_adapter.road_restriction_details.RoadRestrictionDetailsController;
import org.example.citywatch.interface_adapter.road_restriction_details.RoadRestrictionDetailsViewModel;

public final class RoadRestrictionDetailsView extends JPanel {
    private final RoadRestrictionDetailsController controller;
    private final RoadRestrictionDetailsViewModel viewModel;

    private final JTextArea details = new JTextArea(16, 48);
    private final JButton bookmarkButton = new JButton("Bookmark");
    private final JLabel status = new JLabel(" ");
    private Runnable bookmarkAction;;
    private boolean busy;
    private boolean bookmarkAttempted;

    public RoadRestrictionDetailsView(
            final RoadRestrictionDetailsController controller,
            final RoadRestrictionDetailsViewModel viewModel) {
        super(new BorderLayout(8, 8));
        this.controller = controller;
        this.viewModel = viewModel;

        // Use a scrollable, read-only text area for long descriptions.
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        add(new JScrollPane(details), BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(8, 0));
        footer.add(status, BorderLayout.CENTER);
        footer.add(bookmarkButton, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        // Send the selected match to the controller and listen for the
        // updated screen state.
        bookmarkButton.addActionListener(event -> {
            bookmarkAttempted = true;
            runAsync(bookmarkAction, "Saving bookmark...");
        });
        viewModel.addPropertyChangeListener(event -> render());
        updateButton();
    }

    public void showDialog(JFrame owner, String sourceRecordId, String matchedLocationId,
                           String matchedLocationLabel, double distanceMetres) {
        bookmarkAction = () -> controller.bookmark(
                sourceRecordId, matchedLocationId, matchedLocationLabel, distanceMetres);

        JDialog dialog = new JDialog(owner, "Road restriction details", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
        dialog.setContentPane(this);
        dialog.pack();
        dialog.setLocationRelativeTo(owner);

        runAsync(() -> controller.open(
                        sourceRecordId, matchedLocationId, matchedLocationLabel, distanceMetres),
                "Loading details...");

        dialog.setVisible(true);
    }

    private void render() {
        details.setText(viewModel.getDetails());
        details.setCaretPosition(0);

        // Report an error, a confirmed save, or a failed attempt to save.
        if (!viewModel.getError().isEmpty()) {
            status.setText(viewModel.getError());
        } else if (viewModel.isBookmarked()) {
            status.setText("Saved in Bookmarks.");
        } else if (bookmarkAttempted) {
            status.setText("Could not save the bookmark. Try again.");
        } else {
            status.setText(" ");
        }
        updateButton();
    }

    private void updateButton() {
        // Disable repeat clicks while saving and mark reports that are already saved.
        bookmarkButton.setText(viewModel.isBookmarked() ? "Bookmarked" : "Bookmark");
        bookmarkButton.setEnabled(bookmarkAction != null && viewModel.hasDetails()
                && !viewModel.isBookmarked() && !busy);
    }

    private void runAsync(final Runnable action, final String progress) {
        // Cache and profile reads or writes run off the Swing event thread.
        busy = true;
        status.setText(progress);
        updateButton();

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
                    status.setText("Operation interrupted.");
                } catch (ExecutionException exception) {
                    status.setText(
                            "Could not complete the request. Try again.");
                } finally {
                    busy = false;
                    updateButton();
                }
            }
        }.execute();
    }
}
