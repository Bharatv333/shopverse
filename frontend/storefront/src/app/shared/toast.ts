import { ApplicationRef, Component, createComponent, DOCUMENT, EnvironmentInjector, inject, Injectable, input, inputBinding } from '@angular/core';

@Component({
  selector: 'app-toast',
  template: `<div class="toast" role="status">{{ message() }}</div>`,
})
export class Toast {
  readonly message = input.required<string>();
}

@Injectable({ providedIn: 'root' })
export class ToastService {
  private readonly appRef = inject(ApplicationRef);
  private readonly injector = inject(EnvironmentInjector);
  private readonly document = inject(DOCUMENT);

  show(message: string): void {
    const ref = createComponent(Toast, {
      environmentInjector: this.injector,
      bindings: [inputBinding('message', () => message)],   // like [message]="message" in a template
    });
    this.document.body.appendChild(ref.location.nativeElement);   // put its HTML on the page
    this.appRef.attachView(ref.hostView);                         // let change detection reach it
    setTimeout(() => ref.destroy(), 2500);                         // destroy also removes it from the page
  }
}