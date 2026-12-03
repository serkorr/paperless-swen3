import React, { useEffect, useState } from "react";
import {
  ActivityIndicator,
  FlatList,
  StyleSheet,
  Text,
  View,
} from "react-native";

import { SafeAreaView } from "react-native-safe-area-context";

// Spring Boot Backend address on the local Wi-Fi network.
const API_URL = "http://192.168.0.225:8080/api/documents";

// Document data returned by the Backend REST API.
type DocumentItem = {
  id: number;
  title: string;
  filename: string;
  summary: string | null;
};

export default function App() {
  const [documents, setDocuments] = useState<DocumentItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [error, setError] = useState("");

  // Load or refresh documents from the Spring Boot Backend.
  const loadDocuments = async (isRefresh = false) => {
    if (isRefresh) {
      setRefreshing(true);
    }

    try {
      const response = await fetch(API_URL);

      // Handle unsuccessful HTTP responses.
      if (!response.ok) {
        setError("Could not load documents from the Backend.");
        return;
      }

      const data: DocumentItem[] = await response.json();

      setDocuments(data);
      setError("");
    } catch {
      // Handle network or connection errors.
      setError("Could not connect to the Backend.");
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useEffect(() => {
    // Load documents when the application opens.
    void loadDocuments();
  }, []);

  return (
      <SafeAreaView style={styles.container}>
        <View style={styles.header}>
          <Text style={styles.title}>Paperless</Text>
          <Text style={styles.subtitle}>
            Document Management System
          </Text>
        </View>

        <View style={styles.content}>
          <Text style={styles.heading}>My Documents</Text>

          {loading ? (
              <ActivityIndicator
                  size="large"
                  color="#1E3A8A"
                  style={styles.loader}
              />
          ) : (
              <>
                {error ? (
                    <Text style={styles.error}>{error}</Text>
                ) : null}

                <FlatList
                    data={documents}
                    keyExtractor={(item) => item.id.toString()}

                    // Refresh documents when the list is pulled down.
                    refreshing={refreshing}
                    onRefresh={() => {
                      void loadDocuments(true);
                    }}

                    ListEmptyComponent={
                      <Text style={styles.description}>
                        No documents found.
                      </Text>
                    }

                    renderItem={({ item }) => (
                        <View style={styles.card}>
                          <Text style={styles.documentTitle}>
                            {item.title}
                          </Text>

                          <Text style={styles.filename}>
                            {item.filename}
                          </Text>

                          <Text style={styles.summaryLabel}>
                            AI Summary
                          </Text>

                          <Text style={styles.summary}>
                            {item.summary?.replace(/\*\*/g, "") ||
                                "No AI summary available yet."}
                          </Text>
                        </View>
                    )}
                />
              </>
          )}
        </View>
      </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: "#F8FAFC",
  },
  header: {
    backgroundColor: "#1E3A8A",
    padding: 28,
    paddingTop: 60,
  },
  title: {
    fontSize: 32,
    fontWeight: "bold",
    color: "#FFFFFF",
  },
  subtitle: {
    fontSize: 14,
    color: "#DBEAFE",
    marginTop: 6,
  },
  content: {
    flex: 1,
    padding: 20,
  },
  heading: {
    fontSize: 24,
    fontWeight: "bold",
    color: "#0F172A",
    marginBottom: 16,
  },
  loader: {
    marginTop: 40,
  },
  error: {
    color: "#DC2626",
    fontSize: 16,
    marginBottom: 12,
  },
  description: {
    color: "#64748B",
    fontSize: 16,
  },
  card: {
    backgroundColor: "#FFFFFF",
    borderRadius: 12,
    padding: 18,
    marginBottom: 14,
    borderWidth: 1,
    borderColor: "#E2E8F0",
  },
  documentTitle: {
    fontSize: 18,
    fontWeight: "bold",
    color: "#0F172A",
  },
  filename: {
    fontSize: 14,
    color: "#64748B",
    marginTop: 5,
  },
  summaryLabel: {
    fontSize: 14,
    fontWeight: "bold",
    color: "#1E3A8A",
    marginTop: 16,
  },
  summary: {
    fontSize: 14,
    color: "#334155",
    marginTop: 6,
    lineHeight: 21,
  },
});
