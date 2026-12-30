# US-01 : Créer un compte

## Besoin

Un visiteur veut créer un compte pour pouvoir, plus tard, accéder à l'application.

## Règles

- R1. L'email et le mot de passe sont obligatoires : ni null, ni vides, ni composés uniquement d'espaces.
- R3. L'email est unique, sans tenir compte des majuscules ni des espaces autour : `Ben@mail.com` et `ben@mail.com` désignent le même compte.
- R5. Le mot de passe est haché avant d'être enregistré. Il n'est jamais enregistré en clair.
- R6. Le compte est créé avec le statut `PENDING` et le rôle `SIMPLE_USER`, même si la requête contient un autre statut ou un autre rôle.
- R7. La réponse ne contient jamais le mot de passe, ni en clair ni haché.

## Critères d'acceptation

### Cas normal

- CA1. Avec un email et un mot de passe renseignés, le compte est enregistré en `PENDING` avec le rôle `SIMPLE_USER`, et la réponse est 201 Created.
- CA2. Le mot de passe enregistré est différent du mot de passe envoyé.

### Cas d'erreur

- CA3. Email ou mot de passe absent, vide ou composé d'espaces : 400 Bad Request, aucun compte créé.
- CA4. Email déjà utilisé : 409 Conflict, aucun compte créé.
- CA5. Email déjà utilisé, écrit avec d'autres majuscules : 409 Conflict, aucun compte créé.

### Sécurité

- CA6. Une requête contenant le rôle `ADMIN` ou le statut `APPROVED` ne crée jamais un compte administrateur ou approuvé.

## Accès

Route publique : aucun jeton n'est nécessaire.

## Hors périmètre

- La vérification du format de l'email.
- La longueur minimale du mot de passe.
- La validation du compte par un administrateur.
- La connexion.
- La vérification de l'adresse par email.
- La réinitialisation du mot de passe.