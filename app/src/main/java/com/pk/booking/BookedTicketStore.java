
package com.pk.booking;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class BookedTicketStore {

    private static final String PREF_NAME =
            "PK_BOOKED_TICKETS";

    private static final String KEY_TICKETS =
            "tickets";

    private final SharedPreferences preferences;

    public BookedTicketStore(Context context) {
        preferences = context.getSharedPreferences(
                PREF_NAME,
                Context.MODE_PRIVATE
        );
    }

    private JSONArray readTickets() {
        try {
            String data = preferences.getString(
                    KEY_TICKETS, "[]"
            );
            return new JSONArray(data);
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public synchronized boolean saveTicket(
            String pnr,
            String trainNumber,
            String trainName,
            String journeyDate,
            String fromStation,
            String toStation,
            String passengerDetails,
            String pdfUri
    ) {

        if (pnr == null || pnr.trim().isEmpty()) {
            return false;
        }

        try {
            JSONArray oldTickets = readTickets();
            JSONArray newTickets = new JSONArray();

            JSONObject ticket = new JSONObject();

            ticket.put("pnr", pnr.trim());
            ticket.put("trainNumber", safe(trainNumber));
            ticket.put("trainName", safe(trainName));
            ticket.put("journeyDate", safe(journeyDate));
            ticket.put("fromStation", safe(fromStation));
            ticket.put("toStation", safe(toStation));
            ticket.put("passengerDetails",
                    safe(passengerDetails));
            ticket.put("pdfUri", safe(pdfUri));
            ticket.put("bookingStatus", "SUCCESS");
            ticket.put("savedAt", System.currentTimeMillis());

            boolean updated = false;

            for (int i = 0; i < oldTickets.length(); i++) {

                JSONObject old = oldTickets.getJSONObject(i);

                if (pnr.trim().equalsIgnoreCase(
                        old.optString("pnr"))) {

                    newTickets.put(ticket);
                    updated = true;

                } else {
                    newTickets.put(old);
                }
            }

            if (!updated) {
                newTickets.put(ticket);
            }

            return preferences.edit()
                    .putString(KEY_TICKETS,
                            newTickets.toString())
                    .commit();

        } catch (Exception e) {
            return false;
        }
    }

    public synchronized List<JSONObject> getTickets() {

        List<JSONObject> result = new ArrayList<>();
        JSONArray tickets = readTickets();

        for (int i = tickets.length() - 1; i >= 0; i--) {
            JSONObject ticket = tickets.optJSONObject(i);

            if (ticket != null &&
                    "SUCCESS".equals(
                            ticket.optString("bookingStatus"))) {
                result.add(ticket);
            }
        }

        return result;
    }

    public synchronized boolean deleteTicket(String pnr) {

        if (pnr == null || pnr.trim().isEmpty()) {
            return false;
        }

        JSONArray oldTickets = readTickets();
        JSONArray newTickets = new JSONArray();

        boolean deleted = false;

        for (int i = 0; i < oldTickets.length(); i++) {

            JSONObject ticket = oldTickets.optJSONObject(i);

            if (ticket == null) continue;

            if (pnr.trim().equalsIgnoreCase(
                    ticket.optString("pnr"))) {
                deleted = true;
            } else {
                newTickets.put(ticket);
            }
        }

        if (!deleted) return false;

        return preferences.edit()
                .putString(KEY_TICKETS, newTickets.toString())
                .commit();
    }

    public synchronized JSONObject getTicket(String pnr) {

        if (pnr == null) return null;

        JSONArray tickets = readTickets();

        for (int i = 0; i < tickets.length(); i++) {

            JSONObject ticket = tickets.optJSONObject(i);

            if (ticket != null &&
                    pnr.trim().equalsIgnoreCase(
                            ticket.optString("pnr"))) {
                return ticket;
            }
        }

        return null;
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }
}
