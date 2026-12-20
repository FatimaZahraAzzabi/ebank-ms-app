export const environment = {
  /** API Gateway : toutes les API metier passent par ici (/<SERVICE-ID>/...). */
  gatewayUrl: 'http://localhost:9999',
  creditApi: 'http://localhost:9999/CREDIT-SERVICE',
  notificationApi: 'http://localhost:9999/NOTIFICATION-SERVICE',
  keycloak: {
    url: 'http://localhost:8080',
    realm: 'ebank',
    clientId: 'ebank-angular',
  },
  /** Nom du bot Telegram affiche dans la page d'association. */
  telegramBot: 'EbankDemoBot',
};
