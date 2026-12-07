/** @type {import('next').NextConfig} */
const nextConfig = {
  /* config options here */
  images: {
    // Next 16 blocks images from localhost by default; allow it only in local dev
    dangerouslyAllowLocalIP: process.env.NODE_ENV === "development",
    remotePatterns: [
      {
        protocol: "https",
        hostname: "img.spoonacular.com",
        pathname: "/recipes/**",
      },
      {
        protocol: "https",
        hostname: "api.hexhax.store",
        pathname: "/uploads/**",
      },
      {
        protocol: "http",
        hostname: "localhost",
        port: "8080",
        pathname: "/uploads/**",
      },
    ],
  },
};

export default nextConfig;
