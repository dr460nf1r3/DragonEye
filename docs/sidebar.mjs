/** Each page of `src/content/docs/`. `scripts/check-docs-images.sh` finds a page that is not in this list. */
export const sidebar = [
  "index",
  {
    label: "Start",
    items: ["install", "profiles"],
  },
  {
    label: "Dashboards",
    items: [
      "dashboards",
      "variables",
      "panel-data",
      {
        label: "Panels",
        collapsed: true,
        items: [
          "bar-chart",
          "heatmap",
          "histogram",
          "pie-chart",
          "status-history",
          "table",
          "value-charts",
          "candlestick",
          "alert-list",
          "annotations-list",
          "dashboard-list",
          "logs-table",
          "news",
          "diagrams",
          "flame-graphs-and-traces",
        ],
      },
    ],
  },
  {
    label: "Alerts",
    items: ["alerts", "silences", "alert-history"],
  },
  {
    label: "Queries and logs",
    items: ["query-console", "query-history", "logs"],
  },
  {
    label: "Prometheus and services",
    items: ["targets-and-rules", "stack-health"],
  },
  {
    label: "Assistant",
    items: ["assistant", "alert-investigation"],
  },
  {
    label: "Notifications",
    items: ["notifications", "notification-settings", "unifiedpush"],
  },
  {
    label: "Device",
    items: [
      "home-screen",
      "watch",
      "offline",
      "background-updates",
      "backup",
      "appearance",
    ],
  },
  {
    label: "Run the relay",
    items: ["relay", "fcm"],
  },
  {
    label: "Development",
    items: ["development", "translation", "watch-test"],
  },
];
