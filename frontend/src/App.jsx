import { App as AntApp, ConfigProvider } from 'antd'
import viVN from 'antd/locale/vi_VN'
import dayjs from 'dayjs'
import 'dayjs/locale/vi'
import { BrowserRouter } from 'react-router-dom'
import { AuthProvider } from './context/AuthContext'
import { StoreProvider } from './context/StoreContext'
import AppRoutes from './routes/AppRoutes'

dayjs.locale('vi')

const theme = {
  token: {
    colorPrimary: '#2573AC',
    colorSuccess: '#15803D',
    colorWarning: '#B45309',
    colorError: '#DC2626',
    colorText: '#0F172A',
    colorTextSecondary: '#5E7085',
    colorBorder: '#E2E8F0',
    colorBorderSecondary: '#E2E8F0',
    colorBgLayout: '#F8FAFC',
    colorBgContainer: '#FFFFFF',
    fontFamily: "'Instrument Sans', -apple-system, 'Segoe UI', Roboto, sans-serif",
    fontSize: 14,
    borderRadius: 6,
    borderRadiusLG: 8,
    controlHeight: 36,
    boxShadow: 'none',
    boxShadowSecondary: 'none',
    motionDurationMid: '0.15s',
  },
  components: {
    Card: { bodyPadding: 24 },
    Table: { headerBg: '#FFFFFF', headerColor: '#5E7085', headerSplitColor: 'transparent', cellFontSize: 13, cellPaddingBlock: 10, cellPaddingInline: 16, cellFontSizeMD: 13, cellPaddingBlockMD: 10, cellPaddingInlineMD: 16, cellFontSizeSM: 13 },
    Menu: { itemSelectedBg: '#EAF3FB', itemSelectedColor: '#22689C', itemBorderRadius: 6, itemMarginInline: 0, itemPaddingInline: 12, iconMarginInlineEnd: 10 },
    Tabs: { inkBarColor: '#2573AC', itemSelectedColor: '#2573AC' },
  },
}

export default function App() {
  return (
    <ConfigProvider locale={viVN} theme={theme}>
      <AntApp>
        <StoreProvider>
          <AuthProvider>
            <BrowserRouter>
              <AppRoutes />
            </BrowserRouter>
          </AuthProvider>
        </StoreProvider>
      </AntApp>
    </ConfigProvider>
  )
}
