"use client";

import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { apiClient } from "@/lib/api";

export function ApiTest() {
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState<string>("");
  const [error, setError] = useState<string>("");

  const testApiCall = async () => {
    setLoading(true);
    setResult("");
    setError("");

    try {
      // console.log("🧪 Testing API call...");
      const response = await apiClient.getFullMapData();
      // console.log("✅ API call successful:", response);
      setResult(JSON.stringify(response, null, 2));
    } catch (err) {
      console.error("❌ API call failed:", err);
      setError(err instanceof Error ? err.message : String(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Card className="w-full">
      <CardHeader>
        <CardTitle>API Test Component</CardTitle>
      </CardHeader>
      <CardContent>
        <Button onClick={testApiCall} disabled={loading} className="mb-4">
          {loading ? "Testing..." : "Test API Call"}
        </Button>

        {error && (
          <div className="mb-4 p-4 bg-red-50 border border-red-200 rounded">
            <h3 className="font-semibold text-red-800">Error:</h3>
            <pre className="text-red-600 text-sm">{error}</pre>
          </div>
        )}

        {result && (
          <div className="p-4 bg-green-50 border border-green-200 rounded">
            <h3 className="font-semibold text-green-800">Success:</h3>
            <pre className="text-green-600 text-sm overflow-auto max-h-96">
              {result}
            </pre>
          </div>
        )}
      </CardContent>
    </Card>
  );
}
