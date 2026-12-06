import { Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter, map, startWith } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { ROLE_LABELS } from '../../core/auth/session';

@Component({
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  selector: 'app-shell',
  styleUrl: './shell.scss',
  templateUrl: './shell.html',
})
export class Shell {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly session = this.auth.session;
  protected readonly roleLabel = computed(() => {
    const role = this.session()?.role;
    return role ? ROLE_LABELS[role] : '';
  });
  protected readonly isParent = computed(() => this.session()?.role === 'PARENT');
  protected readonly isStudent = computed(() => this.session()?.role === 'STUDENT');
  protected readonly isAdmin = computed(() => this.session()?.role === 'ADMIN');
  protected readonly isStaff = computed(() => ['ADMIN', 'TEACHER'].includes(this.session()?.role ?? ''));
  protected readonly initial = computed(() => this.session()?.name?.charAt(0) ?? '');

  /** عنوان الصفحة في الشريط العلوي يأتي من data في تعريف المسار */
  protected readonly page = toSignal(
    this.router.events.pipe(
      filter((e) => e instanceof NavigationEnd),
      startWith(null),
      map(() => {
        let route = this.router.routerState.snapshot.root;
        while (route.firstChild) route = route.firstChild;
        const title = route.data['title'];
        const subtitle = route.data['subtitle'];
        return {
          title: typeof title === 'string' ? title : '',
          subtitle: typeof subtitle === 'string' ? subtitle : '',
        };
      }),
    ),
    { initialValue: { title: '', subtitle: '' } },
  );

  protected logout(): void {
    this.auth.logout();
    void this.router.navigateByUrl('/login');
  }
}
