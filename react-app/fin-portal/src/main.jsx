import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.jsx'
import { PublicClientApplication } from '@azure/msal-browser';
import { MsalProvider } from '@azure/msal-react';
import { BrowserRouter } from 'react-router-dom';
import { msalConfig } from './authConfig';

const msalInstance = new PublicClientApplication(msalConfig);


createRoot(document.getElementById('root')).render(
  <StrictMode>
    <BrowserRouter>
                <MsalProvider instance={msalInstance}>
                    <App />
                </MsalProvider>
            </BrowserRouter>
  </StrictMode>,
)
