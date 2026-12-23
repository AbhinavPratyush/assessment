import { describe, it, expect } from 'vitest';
import { renderToStaticMarkup } from 'react-dom/server';
import { MemoryRouter } from 'react-router-dom';
import { I18nextProvider } from 'react-i18next';
import { createElement } from 'react';
import i18n from '../../i18n';
import { AuthProvider } from '../../context/AuthContext';
import { LayoutShell } from '../../components/LayoutShell';

describe('Branding header logo', () => {
  it('renders org-logo-small in header preserving aspect ratio without distortion', () => {
    const html = renderToStaticMarkup(
      createElement(
        I18nextProvider,
        { i18n },
        createElement(
          MemoryRouter,
          null,
          createElement(AuthProvider, null, createElement(LayoutShell, null, createElement('div', null, 'Body')))
        )
      )
    );
    expect(html).toContain('/branding/org-logo-small.png');
    expect(html).toContain('alt="Organisation logo"');
    expect(html).toContain('object-contain');
    expect(html).toContain('w-auto');
  });
});

