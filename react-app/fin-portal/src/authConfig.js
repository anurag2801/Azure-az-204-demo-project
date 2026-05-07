// src/authConfig.js
export const msalConfig = {
    auth: {
        clientId: "dbc4ab01-c1ff-41ea-8eef-ff71b734c46b", // From Entra ID App Registration
        authority: "https://login.microsoftonline.com/9f4629d4-e1c0-4ffe-9a7e-d4a0c9872d0c",
        redirectUri: "http://localhost:5173",
    },
    cache: {
        cacheLocation: "sessionStorage",
        storeAuthStateInCookie: false,
    }
};

// Scopes dictate what the token is allowed to access
export const loginRequest = {
    scopes: ["User.Read"] 
};