import type { Metadata } from "next";
import { Inter } from "next/font/google";
import "./globals.css";

const inter = Inter({ subsets: ["latin"] });

export const metadata: Metadata = {
  title: "Map of Reddit - Interactive Community Network",
  description:
    "Explore the Reddit community network with interactive visualizations. Discover subreddit relationships, clusters, and connections.",
  keywords:
    "reddit, subreddit, network, visualization, community, graph, interactive",
  authors: [{ name: "Map of Reddit Team" }],
  openGraph: {
    title: "Map of Reddit - Interactive Community Network",
    description:
      "Explore the Reddit community network with interactive visualizations.",
    type: "website",
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="en">
      <body className={inter.className}>{children}</body>
    </html>
  );
}
