package cz.vspj.pmp.smenarnatop.data;

import androidx.annotation.WorkerThread;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Reads exchange rates from the public REST API of the Czech National Bank
 * (https://api.cnb.cz/cnbapi/). All methods block, call them from a background thread.
 */
public final class CnbApi {

    private static final String BASE_URL = "https://api.cnb.cz/cnbapi/exrates/";
    private static final int TIMEOUT_MS = 15_000;
    /** ČNB publishes the rates once a day, so a short in-memory cache avoids needless requests. */
    private static final long CACHE_MS = 10 * 60 * 1000;

    private static DailyRates cachedDaily;
    private static long cachedAt;

    private CnbApi() {
        // utility class
    }

    /** Current exchange rate list (endpoint /exrates/daily, Czech names). */
    @WorkerThread
    public static synchronized DailyRates fetchDaily(boolean forceRefresh) throws IOException {
        long now = System.currentTimeMillis();
        if (!forceRefresh && cachedDaily != null && now - cachedAt < CACHE_MS) {
            return cachedDaily;
        }
        String json = httpGet(BASE_URL + "daily?lang=CZ");
        cachedDaily = parseDaily(json);
        cachedAt = now;
        return cachedDaily;
    }

    /**
     * Daily rates of one currency for the last {@code months} months, oldest first
     * (endpoint /exrates/daily-currency-month, one request per month).
     */
    @WorkerThread
    public static List<RatePoint> fetchHistory(String code, int months) throws IOException {
        List<RatePoint> points = new ArrayList<>();
        YearMonth current = YearMonth.now();
        for (int i = months - 1; i >= 0; i--) {
            YearMonth month = current.minusMonths(i);
            String json = httpGet(BASE_URL + "daily-currency-month?currency=" + code
                    + "&yearMonth=" + month);
            points.addAll(parseHistory(json));
        }
        points.sort(Comparator.comparing((RatePoint p) -> p.date));
        return points;
    }

    static DailyRates parseDaily(String json) throws IOException {
        try {
            JSONArray array = new JSONObject(json).getJSONArray("rates");
            List<CnbRate> rates = new ArrayList<>();
            LocalDate validFor = null;
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                if (validFor == null) {
                    validFor = LocalDate.parse(o.getString("validFor"));
                }
                rates.add(new CnbRate(
                        o.getString("currencyCode"),
                        o.getString("country"),
                        o.getString("currency"),
                        o.getInt("amount"),
                        o.getDouble("rate")));
            }
            if (rates.isEmpty()) {
                throw new IOException("ČNB returned an empty rate list");
            }
            return new DailyRates(validFor, rates);
        } catch (JSONException | RuntimeException e) {
            throw new IOException("Unexpected ČNB response", e);
        }
    }

    static List<RatePoint> parseHistory(String json) throws IOException {
        try {
            JSONArray array = new JSONObject(json).getJSONArray("rates");
            List<RatePoint> points = new ArrayList<>();
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                points.add(new RatePoint(
                        LocalDate.parse(o.getString("validFor")),
                        o.getDouble("rate"),
                        o.getInt("amount")));
            }
            return points;
        } catch (JSONException | RuntimeException e) {
            throw new IOException("Unexpected ČNB response", e);
        }
    }

    private static String httpGet(String address) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) URI.create(address).toURL().openConnection();
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        connection.setRequestProperty("Accept", "application/json");
        try {
            int status = connection.getResponseCode();
            if (status != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + status + " for " + address);
            }
            try (InputStream in = connection.getInputStream();
                 BufferedReader reader = new BufferedReader(
                         new InputStreamReader(in, StandardCharsets.UTF_8))) {
                StringBuilder body = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    body.append(line);
                }
                return body.toString();
            }
        } finally {
            connection.disconnect();
        }
    }
}
