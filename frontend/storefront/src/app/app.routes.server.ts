import { RenderMode, ServerRoute } from '@angular/ssr';

// How each page is rendered. The order matters: the first match wins.
export const serverRoutes: ServerRoute[] = [
  { path: 'cart', renderMode: RenderMode.Client },        // only lives in the browser (localStorage): no point rendering on the server
  { path: 'products/:id', renderMode: RenderMode.Server }, // rendered fresh for every request: Google sees name, price, description
  { path: '**', renderMode: RenderMode.Server },
];