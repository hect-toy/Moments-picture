/** localStorage puede fallar (modo privado, bloqueado); la app sigue funcionando sin él. */
export function load(key: string): string | null {
  try {
    return window.localStorage.getItem(key);
  } catch {
    return null;
  }
}

export function save(key: string, value: string): void {
  try {
    window.localStorage.setItem(key, value);
  } catch {
    // sin almacenamiento: el invitado tendrá que volver a escribir su nombre
  }
}
