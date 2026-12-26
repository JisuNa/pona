import type { Metadata } from 'next'
import Layout from '@/components/Layout'
import NotFound from '@/views/NotFound'

export const metadata: Metadata = { title: '404 Not Found – PIYONNA' }

// Any URL without a route. It lives at the app root, not behind a (store) catch-all calling notFound(): Next renders
// this file into the server HTML with status 404, while a notFound() thrown by a page is only rendered in the browser.
export default function Page() {
  return (
    <Layout announcement="none">
      <NotFound />
    </Layout>
  )
}
