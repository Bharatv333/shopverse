import { isPlatformBrowser } from '@angular/common';
import { effect, inject, PLATFORM_ID } from '@angular/core';
import { getState, patchState, signalStoreFeature, withHooks } from '@ngrx/signals';

// A reusable store feature: add it to ANY SignalStore and its whole state is saved and restored.
export function withLocalStorage(key: string) {
  return signalStoreFeature(
    withHooks({
      onInit(store) {
        // On the server there is no localStorage (it's Node, not a browser). Do nothing there:
        // the server renders an empty cart, and the browser fills it in a moment later.
        if (!isPlatformBrowser(inject(PLATFORM_ID))) return;
        try {
          const saved = localStorage.getItem(key);
          if (saved) patchState(store, JSON.parse(saved));
        } catch {
          localStorage.removeItem(key);           // broken data: forget it
        }
        effect(() => localStorage.setItem(key, JSON.stringify(getState(store))));
      },
    }),
  );
}