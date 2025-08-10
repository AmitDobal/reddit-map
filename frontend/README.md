# Map of Reddit - Frontend

A modern, interactive web application for exploring the Reddit community network using Next.js, D3.js, and shadcn/ui.

## 🚀 Features

- **Interactive Network Visualization**: Force-directed graph using D3.js
- **Real-time Search**: Search and discover subreddits with autocomplete
- **Subreddit Details**: Comprehensive information about each subreddit
- **Related Communities**: Find similar subreddits with similarity scores
- **Cluster Visualization**: Color-coded community clusters
- **Responsive Design**: Mobile-first approach with Tailwind CSS
- **Modern UI**: Built with shadcn/ui components

## 🛠️ Tech Stack

- **Framework**: Next.js 15 (React 19)
- **Language**: TypeScript
- **Styling**: Tailwind CSS
- **UI Components**: shadcn/ui
- **Visualization**: D3.js
- **Icons**: Lucide React
- **State Management**: React Hooks

## 📦 Installation

1. **Install dependencies**:

   ```bash
   npm install
   ```

2. **Install shadcn/ui components** (if needed):

   ```bash
   npx shadcn@latest add [component-name]
   ```

3. **Start the development server**:

   ```bash
   npm run dev
   ```

4. **Open your browser**:
   ```
   http://localhost:3000
   ```

## 🏗️ Project Structure

```
frontend/
├── app/                    # Next.js app directory
│   ├── layout.tsx         # Root layout
│   ├── page.tsx           # Main page component
│   └── globals.css        # Global styles
├── components/            # React components
│   ├── ui/               # shadcn/ui components
│   ├── SearchBar.tsx     # Search component with autocomplete
│   ├── RedditMap.tsx     # D3.js network visualization
│   ├── SubredditDetails.tsx # Subreddit information sidebar
│   └── LoadingSpinner.tsx # Reusable loading component
├── lib/                  # Utility libraries
│   └── api.ts            # API client and TypeScript interfaces
└── public/               # Static assets
```

## 🎯 Key Components

### SearchBar

- Real-time search with debouncing
- Autocomplete suggestions
- Click outside to close
- Clear search functionality

### RedditMap

- Force-directed graph visualization
- Zoom and pan controls
- Interactive node selection
- Tooltip information
- Cluster legend

### SubredditDetails

- Comprehensive subreddit information
- Statistics and metrics
- Related subreddits list
- External Reddit link

## 🔌 API Integration

The frontend communicates with the backend through the `apiClient` in `/lib/api.ts`:

```typescript
// Search subreddits
const results = await apiClient.searchSubreddits("saas");

// Get full map data
const mapData = await apiClient.getFullMapData();

// Get subreddit-specific map
const focusedData = await apiClient.getSubredditMapData("saas", 20, 0.01);

// Get subreddit details
const details = await apiClient.getSubredditDetails("saas");
```

## 🎨 UI/UX Features

### Responsive Design

- Mobile-first approach
- Adaptive layouts for different screen sizes
- Touch-friendly interactions

### Interactive Elements

- Hover effects on nodes and buttons
- Smooth transitions and animations
- Loading states and error handling

### Accessibility

- Keyboard navigation support
- Screen reader friendly
- High contrast mode support

## 🚀 Development

### Available Scripts

```bash
# Development
npm run dev          # Start development server
npm run build        # Build for production
npm run start        # Start production server
npm run lint         # Run ESLint
npm run type-check   # Run TypeScript type checking
```

### Environment Variables

Create a `.env.local` file:

```env
NEXT_PUBLIC_API_URL=http://localhost:8081/api
```

### Backend Requirements

Make sure the backend is running on `http://localhost:8081` with the following endpoints:

- `GET /api/map/full` - Full map data
- `GET /api/map/subreddit/{name}` - Subreddit-specific map
- `GET /api/search/subreddit?q={query}` - Search subreddits
- `GET /api/subreddit/{name}/details` - Subreddit details
- `GET /api/subreddit/{name}/related` - Related subreddits

## 🎯 Usage

1. **Load the application** - The full Reddit network map loads automatically
2. **Search for subreddits** - Use the search bar to find specific communities
3. **Click on nodes** - Select any subreddit to view details and related communities
4. **Explore clusters** - Use the legend to understand community groupings
5. **Zoom and pan** - Navigate the network using zoom controls or mouse gestures

## 🔧 Customization

### Adding New Components

```bash
# Install new shadcn/ui component
npx shadcn@latest add [component-name]

# Create new custom component
touch components/NewComponent.tsx
```

### Styling

- Use Tailwind CSS classes for styling
- Follow the design system in `globals.css`
- Use shadcn/ui components for consistency

### API Integration

- Add new API methods to `/lib/api.ts`
- Update TypeScript interfaces as needed
- Handle loading and error states

## 🐛 Troubleshooting

### Common Issues

1. **Backend not running**: Ensure the Spring Boot backend is running on port 8081
2. **CORS errors**: Check backend CORS configuration
3. **D3.js errors**: Ensure D3.js is properly installed and imported
4. **TypeScript errors**: Run `npm run type-check` to identify issues

### Performance

- Use React.memo for expensive components
- Implement proper cleanup in useEffect hooks
- Optimize D3.js rendering for large datasets

## 📝 Contributing

1. Follow the existing code structure
2. Use TypeScript for type safety
3. Write modular, reusable components
4. Test on different screen sizes
5. Ensure accessibility compliance

## 📄 License

This project is part of the Map of Reddit application.
