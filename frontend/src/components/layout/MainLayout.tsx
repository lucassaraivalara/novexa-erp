import { Box } from "@mui/material";
import { useState } from "react";
import { Outlet } from "react-router-dom";
import AppHeader from "./AppHeader";
import { layoutTokens } from "./layoutTokens";
import Sidebar from "./Sidebar";

function MainLayout() {
    const [mobileMenuAberto, setMobileMenuAberto] = useState(false);

    return (
        <Box
            sx={{
                display: "flex",
                minHeight: "100dvh",
                width: "100%",
                minWidth: 0,
                backgroundColor: "background.default",
            }}
        >
            <Sidebar
                mobileAberto={mobileMenuAberto}
                aoAbrirMobile={() => setMobileMenuAberto(true)}
                aoFecharMobile={() => setMobileMenuAberto(false)}
            />

            <Box
                sx={{
                    display: "flex",
                    flexGrow: 1,
                    flexDirection: "column",
                    minWidth: 0,
                    minHeight: "100dvh",
                }}
            >
                <AppHeader aoAbrirMenuMobile={() => setMobileMenuAberto(true)} />

                <Box
                    component="main"
                    sx={{
                        flexGrow: 1,
                        width: "100%",
                        minWidth: 0,
                        boxSizing: "border-box",
                        backgroundColor: "background.default",
                        p: layoutTokens.conteudo.padding,
                        pb: {
                            xs: `${layoutTokens.mobileBottomNav.altura + 20}px`,
                            sm: layoutTokens.conteudo.padding.sm,
                            md: layoutTokens.conteudo.padding.md,
                        },
                    }}
                >
                    <Outlet />
                </Box>
            </Box>
        </Box>
    );
}

export default MainLayout;
