# Developer Console

A simple static HTML/JavaScript frontend for managing client applications and viewing API request logs.

## Features

- **Client Applications Management**: Create and delete client applications with secrets and permissions.
- **API Logs Viewer**: View paginated API request logs with filtering by date range.

## Getting Started

### Prerequisites

- Node.js (version 14 or higher)
- A modern web browser
- Access to the backend API (running on http://localhost:8081)

### Running the Application

1. Start the simple Node.js server:
   ```bash
   node server.js
   ```

2. Open your browser and navigate to `http://localhost:3000`.

3. Ensure the backend gateway is running on `http://localhost:8081`.

### Configuration

- The API base URL is hardcoded as `http://localhost:8081`.
- JWT token must be set in localStorage as `jwtToken` before using the app.

## Usage

- **Authentication**: Set your JWT token in browser localStorage with key `jwtToken`.
- **Managing Apps**: Use the "Client Applications" section to create new apps.
- **Viewing Logs**: Switch to "API Logs" to view and filter logs by date.

## Technologies

- HTML5
- JavaScript (ES6+)
- Bootstrap 5 for styling
- Fetch API for HTTP requests