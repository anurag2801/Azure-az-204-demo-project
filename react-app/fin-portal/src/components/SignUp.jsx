// src/components/SignUp.jsx
import { useState } from 'react';

export default function SignUp() {
    const [formData, setFormData] = useState({ email: '', password: '', phone: '', name: '' });
    const [status, setStatus] = useState('');

    const handleSubmit = async (e) => {
        e.preventDefault();
        setStatus('Registering...');
        
        try {
            // This endpoint will be built in our Spring Boot API
            const response = await fetch('http://localhost:8080/api/v1/auth/signup', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(formData)
            });

            if (response.ok) {
                setStatus('Success! Check your email/phone for confirmation, then log in.');
            } else {
                setStatus('Registration failed. Try again.');
            }
        } catch (error) {
            setStatus('Network error. Is the Spring Boot server running?');
        }
    };

    return (
        <div style={{ maxWidth: '400px', margin: 'auto', padding: '20px' }}>
            <h2>Create Financial Account</h2>
            <form onSubmit={handleSubmit} style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
                <input type="text" placeholder="Full Name" required onChange={e => setFormData({...formData, name: e.target.value})} />
                <input type="email" placeholder="Email Address" required onChange={e => setFormData({...formData, email: e.target.value})} />
                <input type="tel" placeholder="Phone Number" required onChange={e => setFormData({...formData, phone: e.target.value})} />
                <input type="password" placeholder="Password" required onChange={e => setFormData({...formData, password: e.target.value})} />
                <button type="submit">Sign Up</button>
            </form>
            <p>{status}</p>
        </div>
    );
}