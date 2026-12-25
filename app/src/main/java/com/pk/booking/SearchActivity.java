
private void showSavedData() {

    SharedPreferences prefs = getSharedPreferences(
            "PK_BOOKING",
            MODE_PRIVATE
    );

    StringBuilder details = new StringBuilder();

    // JOURNEY DETAILS
    if (savedJourney != null) {

        details.append("JOURNEY DETAILS\n");

        details.append("From: ")
                .append(savedJourney.optString("from", "-"));

        details.append("\nTo: ")
                .append(savedJourney.optString("to", "-"));

        details.append("\nDate: ")
                .append(savedJourney.optString("date", "-"));

        details.append("\nClass: ")
                .append(savedJourney.optString("travelClass", "-"));

        details.append("\nQuota: ")
                .append(savedJourney.optString("quota", "-"));

    } else {
        details.append("JOURNEY DETAILS\n");
        details.append("No saved journey found\n");
    }

    // PASSENGER DETAILS
    JSONArray passengers = readArray(
            prefs.getString("passengers", "[]")
    );

    details.append("\n\nPASSENGER DETAILS (")
            .append(passengers.length())
            .append(")");

    if (passengers.length() == 0) {

        details.append("\nNo passenger saved.");

    } else {

        for (int i = 0; i < passengers.length(); i++) {

            JSONObject passenger =
                    passengers.optJSONObject(i);

            if (passenger == null) continue;

            details.append("\n")
                    .append(i + 1)
                    .append(". ")
                    .append(passenger.optString("name", ""));

            details.append(" | Age: ")
                    .append(passenger.optString("age", ""));

            details.append(" | Gender: ")
                    .append(passenger.optString("gender", ""));

            details.append(" | Berth: ")
                    .append(passenger.optString("berth", ""));

            details.append(" | Meal: ")
                    .append(passenger.optString("meal", ""));
        }
    }

    // CHILD DETAILS
    JSONArray children = readArray(
            prefs.getString("children", "[]")
    );

    details.append("\n\nCHILD DETAILS (")
            .append(children.length())
            .append(")");

    if (children.length() == 0) {

        details.append("\nNo child details saved.");

    } else {

        for (int i = 0; i < children.length(); i++) {

            JSONObject child =
                    children.optJSONObject(i);

            if (child == null) continue;

            details.append("\n")
                    .append(i + 1)
                    .append(". ")
                    .append(child.optString("name", ""));

            details.append(" | Age: ")
                    .append(child.optString("age", ""));
        }
    }

    journeyDetails.setText(details.toString());
}
