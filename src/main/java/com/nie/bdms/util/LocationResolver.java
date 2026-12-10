package com.nie.bdms.util;

import com.nie.bdms.model.Donor;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Resolves known Indian hospitals, localities, and cities to WGS84 coordinates
 * so blood requests and donors have immediate geospatial context when available.
 */
public final class LocationResolver {

    public record Coordinates(double latitude, double longitude) {
    }

    private static final Map<String, Coordinates> CITY_COORDS = new LinkedHashMap<>();
    private static final Map<String, String> CITY_ALIASES = new LinkedHashMap<>();
    private static final Map<String, Coordinates> LOCALITY_COORDS = new LinkedHashMap<>();
    private static final Map<String, Coordinates> HOSPITAL_COORDS = new LinkedHashMap<>();

    static {
        // Karnataka cities & towns
        CITY_COORDS.put("mysuru", new Coordinates(12.2958, 76.6394));
        CITY_COORDS.put("bengaluru", new Coordinates(12.9716, 77.5946));
        CITY_COORDS.put("mandya", new Coordinates(12.5218, 76.8951));
        CITY_COORDS.put("mangaluru", new Coordinates(12.9141, 74.8560));
        CITY_COORDS.put("hubballi", new Coordinates(15.3647, 75.1240));
        CITY_COORDS.put("belagavi", new Coordinates(15.8497, 74.4977));
        CITY_COORDS.put("hassan", new Coordinates(13.0068, 76.0996));
        CITY_COORDS.put("tumakuru", new Coordinates(13.3379, 77.1173));
        CITY_COORDS.put("shivamogga", new Coordinates(13.9299, 75.5681));
        CITY_COORDS.put("udupi", new Coordinates(13.3409, 74.7421));
        CITY_COORDS.put("davangere", new Coordinates(14.4644, 75.9218));
        CITY_COORDS.put("ballari", new Coordinates(15.1394, 76.9214));
        CITY_COORDS.put("kalaburagi", new Coordinates(17.3297, 76.8343));

        // Major Indian cities
        CITY_COORDS.put("mumbai", new Coordinates(19.0760, 72.8777));
        CITY_COORDS.put("delhi", new Coordinates(28.6139, 77.2090));
        CITY_COORDS.put("new delhi", new Coordinates(28.6139, 77.2090));
        CITY_COORDS.put("chennai", new Coordinates(13.0827, 80.2707));
        CITY_COORDS.put("hyderabad", new Coordinates(17.3850, 78.4867));
        CITY_COORDS.put("kolkata", new Coordinates(22.5726, 88.3639));
        CITY_COORDS.put("pune", new Coordinates(18.5204, 73.8567));
        CITY_COORDS.put("ahmedabad", new Coordinates(23.0225, 72.5714));
        CITY_COORDS.put("jaipur", new Coordinates(26.9124, 75.7873));
        CITY_COORDS.put("lucknow", new Coordinates(26.8467, 80.9462));
        CITY_COORDS.put("kochi", new Coordinates(9.9312, 76.2673));
        CITY_COORDS.put("thiruvananthapuram", new Coordinates(8.5241, 76.9366));
        CITY_COORDS.put("coimbatore", new Coordinates(11.0168, 76.9558));
        CITY_COORDS.put("madurai", new Coordinates(9.9252, 78.1198));
        CITY_COORDS.put("visakhapatnam", new Coordinates(17.6868, 83.2185));
        CITY_COORDS.put("vijayawada", new Coordinates(16.5062, 80.6480));
        CITY_COORDS.put("chandigarh", new Coordinates(30.7333, 76.7794));
        CITY_COORDS.put("bhopal", new Coordinates(23.2599, 77.4126));
        CITY_COORDS.put("indore", new Coordinates(22.7196, 75.8577));
        CITY_COORDS.put("nagpur", new Coordinates(21.1458, 79.0882));
        CITY_COORDS.put("surat", new Coordinates(21.1702, 72.8311));
        CITY_COORDS.put("vadodara", new Coordinates(22.3072, 73.1812));
        CITY_COORDS.put("patna", new Coordinates(25.5941, 85.1376));
        CITY_COORDS.put("bhubaneswar", new Coordinates(20.2961, 85.8245));
        CITY_COORDS.put("guwahati", new Coordinates(26.1445, 91.7362));
        CITY_COORDS.put("ranchi", new Coordinates(23.3441, 85.3096));
        CITY_COORDS.put("raipur", new Coordinates(21.2514, 81.6296));
        CITY_COORDS.put("dehradun", new Coordinates(30.3165, 78.0322));
        CITY_COORDS.put("amritsar", new Coordinates(31.6340, 74.8723));
        CITY_COORDS.put("varanasi", new Coordinates(25.3176, 82.9739));
        CITY_COORDS.put("agra", new Coordinates(27.1767, 78.0081));
        CITY_COORDS.put("kanpur", new Coordinates(26.4499, 80.3319));
        CITY_COORDS.put("nashik", new Coordinates(19.9975, 73.7898));
        CITY_COORDS.put("udaipur", new Coordinates(24.5854, 73.7125));
        CITY_COORDS.put("jodhpur", new Coordinates(26.2389, 73.0243));
        CITY_COORDS.put("noida", new Coordinates(28.5355, 77.3910));
        CITY_COORDS.put("gurugram", new Coordinates(28.4595, 77.0266));
        CITY_COORDS.put("thane", new Coordinates(19.2183, 72.9781));
        CITY_COORDS.put("navi mumbai", new Coordinates(19.0330, 73.0297));
        CITY_COORDS.put("vellore", new Coordinates(12.9165, 79.1325));
        CITY_COORDS.put("tiruchirappalli", new Coordinates(10.7905, 78.7047));
        CITY_COORDS.put("kozhikode", new Coordinates(11.2588, 75.7804));
        CITY_COORDS.put("panaji", new Coordinates(15.4909, 73.8278));
        CITY_COORDS.put("goa", new Coordinates(15.4909, 73.8278));
        CITY_COORDS.put("srinagar", new Coordinates(34.0837, 74.7973));
        CITY_COORDS.put("jammu", new Coordinates(32.7266, 74.8570));
        CITY_COORDS.put("puducherry", new Coordinates(11.9416, 79.8083));
        CITY_COORDS.put("rajkot", new Coordinates(22.3039, 70.8022));

        // Common alternate spellings
        CITY_ALIASES.put("mysore", "mysuru");
        CITY_ALIASES.put("bangalore", "bengaluru");
        CITY_ALIASES.put("mangalore", "mangaluru");
        CITY_ALIASES.put("hubli", "hubballi");
        CITY_ALIASES.put("belgaum", "belagavi");
        CITY_ALIASES.put("tumkur", "tumakuru");
        CITY_ALIASES.put("shimoga", "shivamogga");
        CITY_ALIASES.put("gulbarga", "kalaburagi");
        CITY_ALIASES.put("bellary", "ballari");
        CITY_ALIASES.put("bombay", "mumbai");
        CITY_ALIASES.put("madras", "chennai");
        CITY_ALIASES.put("calcutta", "kolkata");
        CITY_ALIASES.put("trivandrum", "thiruvananthapuram");
        CITY_ALIASES.put("cochin", "kochi");
        CITY_ALIASES.put("gurgaon", "gurugram");
        CITY_ALIASES.put("baroda", "vadodara");
        CITY_ALIASES.put("benares", "varanasi");
        CITY_ALIASES.put("pondicherry", "puducherry");
        CITY_ALIASES.put("vizag", "visakhapatnam");
        CITY_ALIASES.put("trichy", "tiruchirappalli");
        CITY_ALIASES.put("calicut", "kozhikode");

        // Mysuru localities
        LOCALITY_COORDS.put("mysuru|mg road", new Coordinates(12.2974, 76.6540));
        LOCALITY_COORDS.put("mysuru|kuvempunagar", new Coordinates(12.2882, 76.6275));
        LOCALITY_COORDS.put("mysuru|vijayanagar", new Coordinates(12.3324, 76.6152));
        LOCALITY_COORDS.put("mysuru|gokulam", new Coordinates(12.3274, 76.6256));
        LOCALITY_COORDS.put("mysuru|saraswathipuram", new Coordinates(12.3016, 76.6327));
        LOCALITY_COORDS.put("mysuru|jayalakshmipuram", new Coordinates(12.3176, 76.6250));
        LOCALITY_COORDS.put("mysuru|manandavadi road", new Coordinates(12.2845, 76.6422));
        LOCALITY_COORDS.put("mysuru|irwin road", new Coordinates(12.3131, 76.6515));
        LOCALITY_COORDS.put("mysuru|hebbal", new Coordinates(12.3563, 76.6104));
        LOCALITY_COORDS.put("mysuru|bogadi", new Coordinates(12.3049, 76.6075));
        LOCALITY_COORDS.put("mysuru|nazarbad", new Coordinates(12.3082, 76.6638));

        // Bengaluru & Mandya localities
        LOCALITY_COORDS.put("bengaluru|jayanagar", new Coordinates(12.9299, 77.5824));
        LOCALITY_COORDS.put("bengaluru|indiranagar", new Coordinates(12.9784, 77.6408));
        LOCALITY_COORDS.put("bengaluru|koramangala", new Coordinates(12.9352, 77.6245));
        LOCALITY_COORDS.put("bengaluru|whitefield", new Coordinates(12.9698, 77.7500));
        LOCALITY_COORDS.put("bengaluru|malleshwaram", new Coordinates(13.0031, 77.5643));
        LOCALITY_COORDS.put("bengaluru|yelahanka", new Coordinates(13.1007, 77.5963));
        LOCALITY_COORDS.put("bengaluru|electronic city", new Coordinates(12.8452, 77.6602));
        LOCALITY_COORDS.put("mandya|k r pet", new Coordinates(12.6606, 76.4892));
        LOCALITY_COORDS.put("mandya|kr pet", new Coordinates(12.6606, 76.4892));

        // Specific hospitals (keyed as "city|hospitalToken")
        HOSPITAL_COORDS.put("mysuru|jss hospital", new Coordinates(12.2958, 76.6552));
        HOSPITAL_COORDS.put("mysuru|apollo bgs", new Coordinates(12.2889, 76.6258));
        HOSPITAL_COORDS.put("mysuru|k r hospital", new Coordinates(12.3133, 76.6512));
        HOSPITAL_COORDS.put("mysuru|kr hospital", new Coordinates(12.3133, 76.6512));
        HOSPITAL_COORDS.put("mysuru|nie hospital", new Coordinates(12.2837, 76.6413));
        HOSPITAL_COORDS.put("mysuru|manipal hospital", new Coordinates(12.3238, 76.6660));
        HOSPITAL_COORDS.put("mysuru|columbia asia", new Coordinates(12.3238, 76.6660));
        HOSPITAL_COORDS.put("mysuru|narayana", new Coordinates(12.3455, 76.6285));
        HOSPITAL_COORDS.put("mysuru|kamakshi", new Coordinates(12.2954, 76.6345));

        HOSPITAL_COORDS.put("bengaluru|manipal hospital", new Coordinates(12.9583, 77.6488));
        HOSPITAL_COORDS.put("bengaluru|st. john", new Coordinates(12.9293, 77.6203));
        HOSPITAL_COORDS.put("bengaluru|st john", new Coordinates(12.9293, 77.6203));
        HOSPITAL_COORDS.put("bengaluru|victoria hospital", new Coordinates(12.9634, 77.5737));
        HOSPITAL_COORDS.put("bengaluru|nimhans", new Coordinates(12.9432, 77.5968));
        HOSPITAL_COORDS.put("bengaluru|narayana health", new Coordinates(12.8096, 77.6946));
        HOSPITAL_COORDS.put("bengaluru|fortis", new Coordinates(12.8944, 77.5988));
        HOSPITAL_COORDS.put("bengaluru|apollo", new Coordinates(12.8962, 77.5986));

        HOSPITAL_COORDS.put("delhi|aiims", new Coordinates(28.5672, 77.2100));
        HOSPITAL_COORDS.put("new delhi|aiims", new Coordinates(28.5672, 77.2100));
        HOSPITAL_COORDS.put("mumbai|lilavati", new Coordinates(19.0510, 72.8286));
        HOSPITAL_COORDS.put("mumbai|kokilaben", new Coordinates(19.1312, 72.8249));
        HOSPITAL_COORDS.put("mumbai|kem hospital", new Coordinates(19.0022, 72.8414));
        HOSPITAL_COORDS.put("mumbai|tata memorial", new Coordinates(19.0048, 72.8435));
        HOSPITAL_COORDS.put("chennai|apollo", new Coordinates(13.0631, 80.2518));
        HOSPITAL_COORDS.put("vellore|cmc", new Coordinates(12.9246, 79.1348));
        HOSPITAL_COORDS.put("vellore|christian medical college", new Coordinates(12.9246, 79.1348));
    }

    private LocationResolver() {
    }

    public static Coordinates resolveHospitalCoordinates(String hospitalName, String city, String locality) {
        String normCity = normalizeCity(city);
        String normHospital = normalizeText(hospitalName);
        String normLocality = normalizeText(locality);

        if (!normCity.isEmpty() && !normHospital.isEmpty()) {
            for (Map.Entry<String, Coordinates> entry : HOSPITAL_COORDS.entrySet()) {
                String[] parts = entry.getKey().split("\\|", 2);
                if (parts[0].equals(normCity) && normHospital.contains(parts[1])) {
                    return entry.getValue();
                }
            }
        }

        if (!normCity.isEmpty() && !normLocality.isEmpty()) {
            Coordinates locCoord = LOCALITY_COORDS.get(normCity + "|" + normLocality);
            if (locCoord != null) {
                return applyDeterministicJitter(locCoord, normHospital, 0.004);
            }
        }

        Coordinates cityCoord = CITY_COORDS.get(normCity);
        if (cityCoord != null) {
            return applyDeterministicJitter(cityCoord, normHospital + "|" + normLocality, 0.012);
        }

        return null;
    }

    public static Coordinates resolveDonorCoordinates(Donor donor) {
        if (donor == null) {
            return null;
        }
        String normCity = normalizeCity(donor.getCity());
        String normLocality = normalizeText(donor.getLocality());
        if (!normCity.isEmpty() && !normLocality.isEmpty()) {
            Coordinates locCoord = LOCALITY_COORDS.get(normCity + "|" + normLocality);
            if (locCoord != null) {
                return applyDeterministicJitter(locCoord, donor.getId(), 0.005);
            }
        }
        Coordinates cityCoord = CITY_COORDS.get(normCity);
        if (cityCoord != null) {
            return applyDeterministicJitter(cityCoord, donor.getId() + "|" + normLocality, 0.018);
        }
        return null;
    }

    private static String normalizeCity(String raw) {
        String norm = normalizeText(raw);
        if (norm.isEmpty()) {
            return "";
        }
        return CITY_ALIASES.getOrDefault(norm, norm);
    }

    private static String normalizeText(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private static Coordinates applyDeterministicJitter(Coordinates base, String seed, double maxDeltaDeg) {
        if (seed == null || seed.isBlank()) {
            return base;
        }
        int h = seed.hashCode();
        double latRatio = ((h & 0xFF) / 255.0) * 2.0 - 1.0;
        double lngRatio = (((h >>> 8) & 0xFF) / 255.0) * 2.0 - 1.0;
        double lat = Math.round((base.latitude() + latRatio * maxDeltaDeg) * 100000.0) / 100000.0;
        double lng = Math.round((base.longitude() + lngRatio * maxDeltaDeg) * 100000.0) / 100000.0;
        return new Coordinates(lat, lng);
    }
}
