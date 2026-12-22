import React, { useState } from "react";
import {
  StyleSheet,
  Text,
  View,
  Button,
  ScrollView,
  ActivityIndicator,
} from "react-native";
import { requireNativeModule } from "expo-modules-core";

// Reference our custom Kotlin bridge module
const ValhallaModule = requireNativeModule("ValhallaModule");

export default function App() {
  const [loading, setLoading] = useState(false);
  const [routeResult, setRouteResult] = useState(null);
  const [error, setError] = useState(null);

  const testOfflineRoute = async () => {
    setLoading(true);
    setError(null);
    setRouteResult(null);

    try {
      // 1. Point to the tile archive in internal storage
      const tilesPath =
        "/data/user/0/com.anonymous.ValhallaOffline/files/tiles.tar";

      // 2. Build Valhalla JSON configuration with complete meili node including grid cache
      const valhallaConfig = {
        mjolnir: {
          tile_extract: tilesPath,
          // admin and timezone can be omitted for basic offline routing if not generated/pushed
        },
        loki: {
          actions: [
            "isochrone",
            "locate",
            "optimized_route",
            "route",
            "sources_to_targets",
            "trace_attributes",
            "trace_route",
            "height",
          ],
          logging: {
            color: true,
            level: "INFO",
          },
          service_defaults: {
            radius: 0,
            search_cutoff: 35000,
            node_max_distance: 5000,
            max_routes: 20,
          },
        },
        thor: {
          logging: {
            color: true,
            level: "INFO",
          },
          extended_search: false,
        },
        meili: {
          default: {
            breakage_distance: 2000,
            max_route_distance: 200000,
            max_search_radius: 100,
            sigma_z: 4.0,
            gps_accuracy: 5.0,
            turn_penalty_factor: 200.0,
          },
          grid: {
            size: 500,
            cache_size: 100485760,
          },
        },
        service_limits: {
          isochrone: {
            max_contours: 4,
            max_distance: 200000,
            max_locations: 4,
            max_time: 120,
          },
          auto: {
            max_distance: 5000000,
            max_locations: 20,
            max_matrix_distance: 400000,
            max_matrix_locations: 50,
          },
          route: {
            max_distance: 5000000,
            max_locations: 20,
            max_alternatives: 3,
          },
          trace: {
            max_shape: 10000,
            max_distance: 200000,
            max_locations: 20,
          },
          matrix: {
            max_locations: 50,
            max_distance: 400000,
          },
          skadi: {
            max_shape: 100000,
            max_locations: 1000,
            geojson: false,
          },
          pedestrian: {
            max_distance: 250000,
            max_locations: 50,
            max_matrix_distance: 200000,
            max_matrix_locations: 50,
            min_transit_walking_distance: 1,
            max_transit_walking_distance: 10000,
          },
        },
        costing_options: {
          auto: {
            country_crossing_cost: 0,
          },
        },
      };

      // 3. Initialize Valhalla C++ Engine with config string
      console.log("Initializing Valhalla C++ Engine...");
      await ValhallaModule.init(JSON.stringify(valhallaConfig));

      // 4. Define route request with precise coordinates and search radius
      const routeRequest = {
        locations: [
          {
            lat: 9.7421,
            lon: 118.7591, // Puerto Princesa International Airport
            radius: 5000, // Search up to 5km for a valid road edge
          },
          {
            lat: 9.7431,
            lon: 118.7394, // SM City Puerto Princesa
            radius: 5000, // Search up to 5km for a valid road edge
          },
        ],
        costing: "auto",
        directions_options: {
          units: "km",
        },
      };

      // 5. Query Valhalla engine
      console.log("Calculating route...");
      const response = await ValhallaModule.route(JSON.stringify(routeRequest));

      console.log("Route response received!");
      setRouteResult(response);
    } catch (err) {
      console.error("Valhalla Routing Error:", err);
      setError(err.message || "Failed to compute route.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <View style={styles.container}>
      <Text style={styles.title}>Puerto Princesa Valhalla Offline</Text>

      <Button
        title={loading ? "Calculating..." : "Test Route (Airport ➔ SM)"}
        onPress={testOfflineRoute}
        disabled={loading}
      />

      {loading && (
        <ActivityIndicator size="large" color="#0000ff" style={styles.loader} />
      )}

      {error && (
        <View style={styles.errorBox}>
          <Text style={styles.errorText}>Error: {error}</Text>
        </View>
      )}

      {routeResult && (
        <ScrollView style={styles.resultContainer}>
          <Text style={styles.resultTitle}>Raw Valhalla JSON Response:</Text>
          <Text style={styles.resultText}>{routeResult}</Text>
        </ScrollView>
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    paddingTop: 60,
    paddingHorizontal: 20,
    backgroundColor: "#f5f5f5",
  },
  title: {
    fontSize: 20,
    fontWeight: "bold",
    marginBottom: 20,
    textAlign: "center",
  },
  loader: {
    marginTop: 20,
  },
  errorBox: {
    marginTop: 20,
    padding: 15,
    backgroundColor: "#ffe6e6",
    borderRadius: 8,
    borderWidth: 1,
    borderColor: "#ff9999",
  },
  errorText: {
    color: "#d8000c",
  },
  resultContainer: {
    flex: 1,
    marginTop: 20,
    padding: 10,
    backgroundColor: "#1e1e1e",
    borderRadius: 8,
  },
  resultTitle: {
    color: "#4ec9b0",
    fontWeight: "bold",
    marginBottom: 10,
  },
  resultText: {
    color: "#d4d4d4",
    fontFamily: "monospace",
    fontSize: 12,
  },
});
