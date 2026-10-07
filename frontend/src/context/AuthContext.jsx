import { createContext, useContext, useEffect, useState } from "react";
import { login as loginApi, getCurrentUser } from "../services/authService";

const AuthContext = createContext(null);

export function AuthProvider({ children }) {

    const [token, setToken] = useState(
        localStorage.getItem("token")
    );

    const [user, setUser] = useState(null);
    const [loading, setLoading] = useState(true);

    useEffect(() => {

        if (!token) {
            setLoading(false);
            return;
        }

        getCurrentUser(token)
            .then((userData) => {
                setUser(userData);
            })
            .catch(() => {
                logout();
            })
            .finally(() => {
                setLoading(false);
            });

    }, [token]);

    async function login(username, password) {

        const data = await loginApi(username, password);

        localStorage.setItem("token", data.token);

        setToken(data.token);

        const currentUser = await getCurrentUser(data.token);

        setUser(currentUser);

        return currentUser;
    }

    function logout() {

        localStorage.removeItem("token");
        setToken(null);
        setUser(null);
    }

    const value = {
        token,
        user,
        loading,
        login,
        logout,
        isAuthenticated: !!token,
    };

    return (
        <AuthContext.Provider value={value}>
            {children}
        </AuthContext.Provider>
    );
}

export function useAuth() {
    return useContext(AuthContext);
}