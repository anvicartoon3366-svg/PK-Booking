
package com.pk.booking;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.List;

public class BookedTicketActivity extends Activity {

    private LinearLayout ticketContainer;
    private BookedTicketStore ticketStore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ticketStore = new BookedTicketStore(this);

        createScreen();
        loadTickets();
    }

    private void createScreen() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18, 18, 18, 18);
        root.setBackgroundColor(0xFF101522);

        TextView heading = new TextView(this);
        heading.setText("BOOKED TICKET DETAILS");
        heading.setTextSize(22);
        heading.setTextColor(0xFFFFFFFF);
        heading.setGravity(Gravity.CENTER);
        heading.setPadding(8, 20, 8, 20);

        root.addView(heading);

        TextView subtitle = new TextView(this);
        subtitle.setText(
                "Your successfully saved IRCTC tickets"
        );
        subtitle.setTextColor(0xFFB9C6DC);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(5, 0, 5, 20);

        root.addView(subtitle);

        Button importButton = new Button(this);
        importButton.setText("IMPORT IRCTC TICKET PDF");
        importButton.setOnClickListener(v -> openPdfPicker());

        root.addView(importButton);

        ScrollView scrollView = new ScrollView(this);

        ticketContainer = new LinearLayout(this);
        ticketContainer.setOrientation(
                LinearLayout.VERTICAL
        );
        ticketContainer.setPadding(0, 15, 0, 15);

        scrollView.addView(ticketContainer);

        root.addView(scrollView,
                new LinearLayout.LayoutParams(
                        -1, 0, 1
                ));

        setContentView(root);
    }

    private void loadTickets() {

        ticketContainer.removeAllViews();

        List<JSONObject> tickets =
                ticketStore.getTickets();

        if (tickets.isEmpty()) {

            TextView empty = new TextView(this);
            empty.setText(
                    "No booked tickets saved yet.\n\n" +
                    "Download your official IRCTC ticket PDF " +
                    "and import it here."
            );
            empty.setTextColor(0xFFFFFFFF);
            empty.setTextSize(16);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(20, 60, 20, 60);

            ticketContainer.addView(empty);
            return;
        }

        for (JSONObject ticket : tickets) {
            addTicketCard(ticket);
        }
    }

    private void addTicketCard(JSONObject ticket) {

        String pnr = ticket.optString("pnr");
        String train = ticket.optString("trainName");
        String trainNumber =
                ticket.optString("trainNumber");
        String date = ticket.optString("journeyDate");
        String from = ticket.optString("fromStation");
        String to = ticket.optString("toStation");
        String pdfUri = ticket.optString("pdfUri");

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(16, 16, 16, 16);
        card.setBackgroundColor(0xFF202B3D);

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);
        cardParams.setMargins(0, 0, 0, 18);

        TextView status = new TextView(this);
        status.setText("BOOKING SUCCESSFUL");
        status.setTextColor(0xFF55E6A5);
        status.setTextSize(14);

        card.addView(status);

        addText(card, "PNR: " + pnr);
        addText(card, "Train: " + train);
        addText(card, "Train Number: " + trainNumber);
        addText(card, "Journey Date: " + date);
        addText(card, "From: " + from);
        addText(card, "To: " + to);

        Button viewPdf = new Button(this);
        viewPdf.setText("VIEW TICKET PDF");

        viewPdf.setOnClickListener(v -> {
            if (pdfUri == null || pdfUri.isEmpty()) {
                Toast.makeText(this,
                        "Ticket PDF not available",
                        Toast.LENGTH_SHORT).show();
            } else {
                openPdf(pdfUri);
            }
        });

        card.addView(viewPdf);

        Button downloadPdf = new Button(this);
        downloadPdf.setText("DOWNLOAD / SHARE PDF");

        downloadPdf.setOnClickListener(v -> {
            if (pdfUri == null || pdfUri.isEmpty()) {
                Toast.makeText(this,
                        "Ticket PDF not available",
                        Toast.LENGTH_SHORT).show();
            } else {
                sharePdf(pdfUri);
            }
        });

        card.addView(downloadPdf);

        Button delete = new Button(this);
        delete.setText("DELETE TICKET");

        delete.setOnClickListener(v ->
                confirmDelete(pnr));

        card.addView(delete);

        ticketContainer.addView(card, cardParams);
    }

    private void addText(
            LinearLayout layout,
            String value
    ) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextColor(0xFFFFFFFF);
        text.setTextSize(15);
        text.setPadding(0, 7, 0, 7);

        layout.addView(text);
    }

    private void openPdfPicker() {

        Intent intent = new Intent(
                Intent.ACTION_OPEN_DOCUMENT
        );

        intent.setType("application/pdf");
        intent.addCategory(Intent.CATEGORY_OPENABLE);

        startActivityForResult(intent, 1001);
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        super.onActivityResult(
                requestCode, resultCode, data
        );

        if (requestCode == 1001 &&
                resultCode == RESULT_OK &&
                data != null &&
                data.getData() != null) {

            Uri uri = data.getData();

            String selectedPdf = uri.toString();

            getSharedPreferences(
                    "PK_PENDING_TICKET_PDF",
                    MODE_PRIVATE
            ).edit()
                    .putString("selected_pdf", selectedPdf)
                    .apply();

            Toast.makeText(this,
                    "PDF selected. Ticket details entry will be added next.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void openPdf(String value) {

        try {
            Uri uri = Uri.parse(value);

            Intent intent = new Intent(
                    Intent.ACTION_VIEW
            );

            intent.setDataAndType(
                    uri, "application/pdf"
            );

            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            startActivity(intent);

        } catch (Exception e) {
            Toast.makeText(this,
                    "PDF viewer not available",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void sharePdf(String value) {

        try {
            Uri uri = Uri.parse(value);

            Intent intent = new Intent(
                    Intent.ACTION_SEND
            );

            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM, uri);

            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            startActivity(Intent.createChooser(
                    intent, "Share Ticket PDF"
            ));

        } catch (Exception e) {
            Toast.makeText(this,
                    "Unable to share PDF",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmDelete(String pnr) {

        new AlertDialog.Builder(this)
                .setTitle("Delete Ticket?")
                .setMessage(
                        "Are you sure you want to delete PNR " +
                        pnr + "?"
                )
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("DELETE",
                        (dialog, which) -> {

                            ticketStore.deleteTicket(pnr);
                            loadTickets();

                            Toast.makeText(this,
                                    "Ticket deleted",
                                    Toast.LENGTH_SHORT).show();
                        })
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (ticketContainer != null) {
            loadTickets();
        }
    }
}
