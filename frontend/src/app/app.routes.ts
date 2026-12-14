import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { AuthStore } from './core/auth/auth.store';
import { authGuard, guestGuard } from './core/auth/guards';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'Volt³ | Electric road trips with the charging stops planned',
    loadComponent: () => import('./features/landing/landing.page'),
  },
  {
    path: 'login',
    title: 'Log in | Volt³',
    canMatch: [guestGuard],
    loadComponent: () => import('./features/auth/login.page'),
  },
  {
    path: 'register',
    title: 'Create account | Volt³',
    canMatch: [guestGuard],
    loadComponent: () => import('./features/auth/register.page'),
  },
  {
    path: 's/:token',
    title: 'Shared trip | Volt³',
    loadComponent: () => import('./features/shared-trip/shared-trip.page'),
  },
  {
    path: 'styleguide',
    title: 'Volt³ style guide',
    loadComponent: () => import('./features/styleguide/styleguide.page'),
  },
  {
    path: 'support',
    canMatch: [() => !inject(AuthStore).isLoggedIn()],
    title: 'Support | Volt³',
    loadComponent: () => import('./features/support/support.page'),
  },
  {
    path: '',
    canMatch: [authGuard],
    loadComponent: () => import('./features/shell/shell').then((m) => m.Shell),
    children: [
      {
        path: 'plan',
        title: 'Plan | Volt³',
        loadComponent: () => import('./features/planner/planner.page'),
      },
      {
        path: 'trips',
        title: 'Trips | Volt³',
        loadComponent: () => import('./features/trips/trips.page'),
      },
      {
        path: 'garage',
        title: 'Garage | Volt³',
        loadComponent: () => import('./features/garage/garage.page'),
      },
      {
        path: 'profile',
        title: 'Account | Volt³',
        loadComponent: () => import('./features/profile/profile.page'),
      },
      {
        path: 'support',
        title: 'Support | Volt³',
        loadComponent: () => import('./features/support/support.page'),
      },
    ],
  },
  {
    path: '**',
    title: 'Page not found | Volt³',
    loadComponent: () => import('./features/not-found/not-found.page'),
  },
];
