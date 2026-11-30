import { RenderMode, ServerRoute } from '@angular/ssr';

// التطبيق خلف تسجيل دخول والجلسة في المتصفح، فلا فائدة من العرض على الخادم.
export const serverRoutes: ServerRoute[] = [
  {
    path: '**',
    renderMode: RenderMode.Client,
  },
];
