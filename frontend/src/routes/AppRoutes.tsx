import { lazy, type ReactNode } from "react";
import { Navigate, Outlet, Route, Routes } from "react-router-dom";
import MainLayout from "../components/layout/MainLayout";
import RouteContent from "./RouteContent";
const Login = lazy(() => import("../pages/Login/Login"));
const RecuperacaoSenha = lazy(() => import("../pages/Login/RecuperacaoSenha"));
import { obterSessao, possuiSessao } from "../utils/auth/sessao";
import { podeGerenciarUsuarios } from "../utils/auth/perfis";
import { rotaPdv, rotasInternas } from "./navigation";

type RotaPublicaProps = {
    children: ReactNode;
};

function RotaProtegida() {
    return possuiSessao() ? <Outlet /> : <Navigate to="/login" replace />;
}

function RotaPublica({ children }: RotaPublicaProps) {
    return possuiSessao() ? <Navigate to="/dashboard" replace /> : children;
}

function RedirecionamentoInicial() {
    return (
        <Navigate
            to={possuiSessao() ? "/dashboard" : "/login"}
            replace
        />
    );
}

function AppRoutes() {
    return (
        <Routes>
            <Route path="/recuperar-senha" element={<RouteContent><RecuperacaoSenha /></RouteContent>} />
            <Route path="/redefinir-senha" element={<RouteContent><RecuperacaoSenha /></RouteContent>} />
            <Route
                path="/login"
                element={
                    <RotaPublica>
                        <RouteContent><Login /></RouteContent>
                    </RotaPublica>
                }
            />

            <Route element={<RotaProtegida />}>
                <Route path={rotaPdv.caminho} element={<RouteContent>{rotaPdv.elemento}</RouteContent>} />
                <Route element={<MainLayout />}>
                    {rotasInternas.map((rota) => (
                        <Route
                            key={rota.caminho}
                            path={rota.caminho}
                            element={rota.caminho === "usuarios" && !podeGerenciarUsuarios(obterSessao()?.perfil)
                                ? <Navigate to="/dashboard" replace /> : <RouteContent key={rota.caminho}>{rota.elemento}</RouteContent>}
                        />
                    ))}
                </Route>
            </Route>

            <Route
                path="/inicio"
                element={<Navigate to="/dashboard" replace />}
            />
            <Route path="/" element={<RedirecionamentoInicial />} />
            <Route path="*" element={<RedirecionamentoInicial />} />
        </Routes>
    );
}

export default AppRoutes;
