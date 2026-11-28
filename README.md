<p align="center"><img src="docs/assets/banner.png" alt="visual-document: Generates a browsable visual reference site for Clojure core functions" width="880"></p>

<p align="center"><strong>Generates a browsable visual reference site for Clojure core functions</strong></p>

<p align="center"><a href="LICENSE"><img src="https://img.shields.io/github/license/conao3/clojure-visual-document" alt="License"></a> <a href="https://github.com/conao3/clojure-visual-document/stargazers"><img src="https://img.shields.io/github/stars/conao3/clojure-visual-document?style=flat" alt="GitHub stars"></a></p>

<p align="center"><a href="#features">Features</a> | <a href="#getting-started">Getting Started</a> | <a href="#build">Build</a> | <a href="#license">License</a></p>

<h1>visual-document</h1>

A static site generator for creating visual documentation and cheatsheets for Clojure core functions.

## Overview

This project generates a clean, browsable reference site for `clojure.core` functions. Built with Clojure and designed with Adobe Spectrum design tokens, it produces static HTML that can be deployed anywhere.

## Features

- Static site generation using Stasis
- HTML templating with Hiccup
- Built-in development server with hot reload
- Adobe Spectrum design system for consistent styling
- Cloudflare Pages deployment ready

## Requirements

- Clojure 1.12+
- Nix (optional, for reproducible builds)

## Getting Started

### Development Server

Start the local development server on port 8080:

```bash
make dev
```

Or run directly:

```bash
clojure -X visual-document.core/start-server
```

The screenshots below show the development server with the `clojure.core` data included in this repository.

The page for a var (`/ns/clojure/core/*print-length*/`):

<img src="images/function.png" width="837" alt="Page for *print-length* with its docstring and metadata">

The list of all pages (`/sitemap/`, top part):

<img src="images/sitemap.png" width="837" alt="Sitemap page with links to the generated pages">

### Build

Generate static files to the `target/` directory:

```bash
make build
```

### Run Tests

```bash
make test
```

### Deploy

Deploy to Cloudflare Pages:

```bash
make deploy
```

## Project Structure

```
src/visual_document/
  core.clj          # Main entry point, site configuration
  pages/            # Page generators
    index.clj       # Home page
    ns.clj          # Namespace documentation pages
    sitemap.clj     # Sitemap generator
resources/
  public/           # Static assets
  prd/              # Production data (YAML definitions)
```

## License

Apache License 2.0
