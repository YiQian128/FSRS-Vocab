import './lit-setup'
import './styles/index.css'
import './app-root'
import { initApp } from './state/init'
import { initTheme } from './utils/theme'

initTheme()
void initApp()
