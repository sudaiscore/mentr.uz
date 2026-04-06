/** @type {import('next').NextConfig} */
const nextConfig = {
  // Enable strict React mode
  reactStrictMode: true,

  // Emit a standalone runtime bundle for container deployments.
  output: 'standalone',

  // Transpile shared workspace packages
  transpilePackages: ['@mentr/types'],

  // Experimental: optimized package imports
  experimental: {
    optimizePackageImports: ['framer-motion'],
  },

  images: {
    remotePatterns: [
      // Supabase Storage (for file uploads in production)
      {
        protocol: 'https',
        hostname: '*.supabase.co',
        pathname: '/storage/v1/object/public/**',
      },
    ],
  },
};

export default nextConfig;
