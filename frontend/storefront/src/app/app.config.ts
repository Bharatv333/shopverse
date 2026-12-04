import { ApplicationConfig, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, withComponentInputBinding } from '@angular/router';
import { routes } from './app.routes';
import { provideHttpClient, withFetch } from '@angular/common/http';
import { provideApi } from './api';
import { API_URL } from './api-url';
import { provideClientHydration, withEventReplay } from '@angular/platform-browser';

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes, withComponentInputBinding()), // route params AND query params arrive as component inputs
    provideHttpClient(withFetch()),
    provideApi(API_URL),      // base URL for the generated services
    provideClientHydration(withEventReplay()),       // reuse the server's HTML; replay clicks made before the JS loaded
  ],
};
