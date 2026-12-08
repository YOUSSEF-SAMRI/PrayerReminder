package com.tawkit.core;

public interface AuthService {

    /** Vrai si un mot de passe admin a déjà été défini (sinon: premier lancement). */
    boolean isPasswordSet();

    /** Définit ou change le mot de passe (stocke hash + sel + itérations, jamais le clair). */
    void setPassword(char[] newPassword);

    /** Tente une connexion. Compte les échecs; après 5 échecs, verrouille 5 minutes. */
    boolean login(char[] password);

    /** Déconnecte l'admin. */
    void logout();

    /** Vrai si l'admin est connecté et non expiré (5 min d'inactivité). */
    boolean isLoggedIn();

    /** À appeler à chaque action admin pour repousser l'expiration. */
    void touch();

    /** Vrai si le verrouillage est actif. */
    boolean isLocked();

    /** Secondes restantes de verrouillage (0 si non verrouillé). */
    long lockRemainingSeconds();
}