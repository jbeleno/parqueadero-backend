package com.usco.parqueaderos_api.auth.acceso;

/** Hasta dónde llega quien hace la petición. Con varios roles gana el más amplio. */
public enum Alcance {
    /** SUPER_ADMIN: todas las empresas. */
    TODO,
    /** ADMIN: los parqueaderos de su empresa. */
    EMPRESA,
    /** ADMIN_PARQUEADERO y OPERARIO_CAJA: los parqueaderos que tiene asignados. */
    PARQUEADEROS,
    /** USER: lo suyo, y en lectura los datos de su empresa. */
    PROPIO
}
