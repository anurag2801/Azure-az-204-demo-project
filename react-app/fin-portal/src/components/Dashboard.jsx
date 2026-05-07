// src/components/Dashboard.jsx
import { useMsal } from "@azure/msal-react";
import { useState } from "react";
import { loginRequest } from "../authConfig";

export default function Dashboard() {
    const { instance, accounts } = useMsal();
    const [transactions, setTransactions] = useState([]);
    const [amount, setAmount] = useState('');

    // Helper function to get the secure token
    const getToken = async () => {
        const request = { ...loginRequest, account: accounts[0] };
        try {
            const response = await instance.acquireTokenSilent(request);
            return response.accessToken;
        } catch (e) {
            // Fallback to popup if silent acquisition fails (e.g., token expired)
            const response = await instance.acquireTokenPopup(request);
            return response.accessToken;
        }
    };

    // READ Operation
    const fetchTransactions = async () => {
        const token = await getToken();
        // Will connect to Spring Boot Azure SQL endpoint
        const response = await fetch("http://localhost:8080/api/v1/transactions", {
            headers: { Authorization: `Bearer ${token}` }
        });
        if(response.ok) setTransactions(await response.json());
    };

    // CREATE Operation
    const addTransaction = async (e) => {
        e.preventDefault();
        const token = await getToken();
        
        await fetch("http://localhost:8080/api/v1/transactions", {
            method: "POST",
            headers: { 
                "Content-Type": "application/json",
                Authorization: `Bearer ${token}` 
            },
            body: JSON.stringify({ amount: parseFloat(amount), type: "DEPOSIT" })
        });
        
        setAmount('');
        fetchTransactions(); // Refresh list
    };

    return (
        <div>
            <h2>Welcome, {accounts[0]?.name}</h2>
            
            <form onSubmit={addTransaction}>
                <input type="number" value={amount} onChange={(e) => setAmount(e.target.value)} placeholder="Amount" />
                <button type="submit">Add Deposit</button>
            </form>

            <button onClick={fetchTransactions} style={{ marginTop: '20px' }}>Load Ledger</button>
            
            <ul>
                {transactions.map((t, index) => (
                    <li key={index}>${t.amount} - {t.type}</li>
                ))}
            </ul>
        </div>
    );
}