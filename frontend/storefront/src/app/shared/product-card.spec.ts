import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { ProductSummary } from '../api';
import { ProductCard } from './product-card';

describe('ProductCard', () => {
  const mouse: ProductSummary = {
    id: 2, name: 'Wireless Mouse', brand: 'ShopVerse Basics', slug: 'wireless-mouse',
    price: 799, currency: 'INR', categoryName: 'Electronics',
  };
  let fixture: ComponentFixture<ProductCard>;
  let el: HTMLElement;
  const text = (selector: string) => el.querySelector(selector)?.textContent?.replace(/\s+/g, ' ').trim();  // ignore extra spaces

  beforeEach(async () => {
    TestBed.configureTestingModule({ providers: [provideRouter([])] });   // routerLink needs a router
    fixture = TestBed.createComponent(ProductCard);
    fixture.componentRef.setInput('product', mouse);   // how a test sets a signal input
    await fixture.whenStable();                        // zoneless: wait for Angular to render
    el = fixture.nativeElement;
  });

  it('shows name, category, brand and price', () => {
    expect(text('h3')).toBe('Wireless Mouse');
    expect(text('.muted')).toBe('Electronics · ShopVerse Basics');
    expect(text('.price')).toBe('₹799');
  });

  it('links to the product page', () => {
    expect(el.querySelector('a')?.getAttribute('href')).toBe('/products/2');
  });

  it('emits addToCart with the product when the button is clicked', () => {
    let emitted: ProductSummary | undefined;
    fixture.componentInstance.addToCart.subscribe(p => (emitted = p));   // outputs can be subscribed to
    el.querySelector('button')!.click();
    expect(emitted).toEqual(mouse);
  });

  it('updates when the input changes', async () => {
    fixture.componentRef.setInput('product', { ...mouse, name: 'Gaming Mouse', brand: undefined });
    await fixture.whenStable();
    expect(text('h3')).toBe('Gaming Mouse');
    expect(text('.muted')).toBe('Electronics');
  });
});