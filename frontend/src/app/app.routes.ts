import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { capturarTokenTelegram } from './core/notificacoes/capturar-token-telegram';

const rotas: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'BYG Barbearia | Barbearia em João Pessoa',
    loadComponent: () => import('./features/inicio/inicio').then((m) => m.Inicio),
  },
  {
    path: 'agendar',
    title: 'Agendar horário | BYG Barbearia',
    loadComponent: () => import('./features/agendamento/agendar/agendar').then((m) => m.Agendar),
  },
  {
    path: 'login',
    title: 'Entrar | BYG Barbearia',
    loadComponent: () => import('./features/auth/login/login').then((m) => m.Login),
  },
  {
    path: 'cadastro',
    title: 'Criar conta | BYG Barbearia',
    loadComponent: () => import('./features/auth/cadastro/cadastro').then((m) => m.Cadastro),
  },
  {
    path: 'meus-agendamentos',
    title: 'Meus agendamentos | BYG Barbearia',
    canActivate: [authGuard],
    data: { papel: 'CLIENTE' },
    loadComponent: () =>
      import('./features/meus-agendamentos/meus-agendamentos').then((m) => m.MeusAgendamentos),
  },
  {
    path: 'painel',
    title: 'Painel do barbeiro | BYG Barbearia',
    canActivate: [authGuard],
    data: { papel: 'BARBEIRO' },
    loadComponent: () => import('./features/painel/painel').then((m) => m.Painel),
  },
];

export const routes: Routes = [
  ...rotas.map((rota) => ({
    ...rota,
    canMatch: [capturarTokenTelegram, ...(rota.canMatch ?? [])],
  })),
  { path: '**', redirectTo: '' },
];
