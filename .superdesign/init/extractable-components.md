# Extractable components

## Layout Components

## OperatingShellDesktop
- Source: `frontend/components/operating-shell/operating-shell.tsx`
- Category: layout
- Description: White 64px header (Inncosa logo + burgundy-ruled "Rentas" wordmark, avatar user menu) + 232px burgundy sidebar with nav links and outlined "Nueva renta" CTA
- Extractable props: activeItem (string, default: "/"), showUsers (boolean, default: true)
- Hardcoded: logo image, nav labels (Hoy, Rentas, Calendario, Máquinas, Clientes, Reportes, Usuarios), tabler icons, CSS

## BottomNav
- Source: `frontend/components/operating-shell/operating-shell.tsx`
- Category: layout
- Description: Phone bottom bar: Hoy, Rentas, center burgundy "Nueva renta", Máquinas, Más
- Extractable props: activeItem (string, default: "/")
- Hardcoded: labels, icons, CSS

## Basic Components

## EquipmentCode
- Source: `frontend/features/equipment/equipment-code.tsx`
- Category: basic
- Description: Machine code as riveted inventory plate
- Extractable props: code (string), size (string, default: "md")
- Hardcoded: plate styling
