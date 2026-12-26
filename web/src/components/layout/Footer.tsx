'use client'

import { useState } from 'react'
import { contact, footerMenus, social, trustpilotHref } from '../../data/navigation'
import { ChevronDownSvg, Icon, NavLink } from './shared'

// Live text colors: theme Tailwind text-semantic-text-primary/-secondary rendered the ZDS grays (#292b2b / #606567).
const pinkTop = '[border-top:1px_solid_#F0D9E9] lg:[border-top:none]'
// Desktop column titles: 18px semibold with -0.02em tracking.
const colTitle = 'typo-18-semibold lg:mb-[6px] lg:tracking-[-0.02em]!'

function FooterMenu({ menu }: { menu: (typeof footerMenus)[number] }) {
  const [open, setOpen] = useState(false)
  return (
    <div className={`flex flex-col py-4 lg:w-[160px] lg:min-w-[160px] lg:py-0 ${pinkTop}`}>
      <p className={`hidden text-semantic-text-primary lg:block ${colTitle}`}>{menu.title}</p>
      <button
        className="group typo-16-semibold flex h-[35px] w-full items-center justify-between pr-1 text-palette-gray-800 lg:hidden"
        aria-expanded={open}
        type="button"
        onClick={() => setOpen(!open)}
      >
        <span>{menu.title}</span>
        <Icon size={20} iconColor="var(--color-semantic-icon-primary)" className="[&>svg]:transition-transform [&>svg]:duration-200 [&>svg]:ease-[ease] group-aria-expanded:[&>svg]:rotate-180">
          <ChevronDownSvg />
        </Icon>
      </button>
      <ul className={`m-0 list-none flex-col gap-[14px] px-0 pt-4 pb-0 lg:flex lg:gap-0 lg:p-0 ${open ? 'flex' : 'hidden'}`} aria-hidden={!open}>
        {menu.items.map((it) => (
          <li key={it.title} className="flex min-h-[35px] items-center">
            <NavLink
              href={it.href}
              className="typo-16-medium lg:typo-12-medium flex h-full w-full items-center text-palette-gray-800 hover:underline lg:relative lg:-left-[6px] lg:h-[33px] lg:min-h-[30px] lg:px-[6px]"
            >
              {it.title}
            </NavLink>
          </li>
        ))}
      </ul>
    </div>
  )
}

// footer-group: piyonna_footer_community (newsletter, menus, social) and piyonna_footer_contact. The group's first
// section (content_section) is empty on live and renders nothing.
export default function Footer() {
  const [email, setEmail] = useState('')
  const [contactOpen, setContactOpen] = useState(true)
  const [policies, ...rest] = footerMenus

  return (
    <>
      <section className="bg-[#F9EBF3]">
        <div className="mx-auto flex max-w-[1024px] flex-col px-4 pt-8 pb-4 lg:flex-row lg:items-start min-[1048px]:px-0 min-[1048px]:py-8">
          <div className="flex flex-col gap-3 lg:mr-[clamp(24px,3vw,42px)] lg:min-w-0 lg:flex-auto">
            <div className="flex items-center gap-2">
              <Icon size={16} iconColor="var(--color-semantic-fill-strong)">
                <svg xmlns="http://www.w3.org/2000/svg" width="32" height="32" viewBox="0 0 32 32" fill="none">
                    <path
                      d="M26.6877 16.2511V15.749C29.909 14.6559 32 11.4904 32 8.00052C32 3.58288 28.4192 0 23.9995 0C20.5075 0 17.3338 2.08485 16.2428 5.31233H15.7552C14.6642 2.08485 11.4925 0 8.00052 0C3.58081 0 0 3.58081 0 8.00052C0 11.4904 2.09104 14.658 5.31233 15.749V16.2511C2.09104 17.3441 0 20.5096 0 23.9995C0 28.4171 3.58081 32 8.00052 32C11.4925 32 14.6662 29.9152 15.7572 26.6877H16.2449C17.3358 29.9152 20.5075 32 24.0016 32C28.4192 32 32.0021 28.4192 32.0021 23.9995C32.0021 20.5096 29.911 17.342 26.6897 16.2511H26.6877ZM25.2682 25.2785C24.7041 25.8426 21.5055 28.539 17.9598 24.9789C17.1747 24.1916 16.6436 23.3073 16.2903 22.4126H15.7076C15.3543 23.3094 14.8233 24.1916 14.0381 24.9789C10.4924 28.539 7.29386 25.8405 6.72977 25.2785C6.09957 24.6483 3.46923 21.5159 7.02938 17.9702C7.81456 17.1871 8.69478 16.6581 9.5874 16.3048V15.7138C8.69478 15.3605 7.81662 14.8295 7.02938 14.0484C3.46923 10.5027 6.16775 7.30419 6.72977 6.7401C7.35998 6.1099 10.4924 3.47956 14.0381 7.03971C14.8171 7.82282 15.3481 8.69891 15.7014 9.5874H16.2986C16.6519 8.69891 17.1809 7.82282 17.9619 7.03971C21.5076 3.47956 24.64 6.11197 25.2702 6.7401C25.8343 7.30419 28.5308 10.5027 24.9706 14.0484C24.1854 14.8315 23.3052 15.3605 22.4126 15.7138V16.3048C23.3052 16.6581 24.1834 17.1891 24.9706 17.9702C28.5308 21.5159 25.9004 24.6483 25.2702 25.2785H25.2682Z"
                      fill="currentColor"
                    />
                    <path d="M18.6824 18.6824C20.1639 17.2009 20.1639 14.7958 18.6824 13.3143C17.2009 11.8327 14.7958 11.8327 13.3143 13.3143C11.8327 14.7958 11.8327 17.2009 13.3143 18.6824C14.7958 20.1639 17.2009 20.1639 18.6824 18.6824Z" fill="currentColor" />
                </svg>
              </Icon>
              <h2 className="typo-18-semibold m-0 text-semantic-text-primary">Join Our Community</h2>
            </div>
            <p className="typo-14-medium lg:typo-12-medium my-0 text-semantic-text-primary">Sign up for K-Beauty tips, exclusive deals, and more surprises from us.</p>
            <div>
              <form className="w-full lg:py-[2px]" onSubmit={(e) => e.preventDefault()}>
                <div className="flex items-center gap-1 rounded-[8px] border border-[#e0e0e0] bg-white py-[6px] pr-[6px] pl-4">
                  <input
                    type="text"
                    inputMode="email"
                    className="typo-15-medium min-w-0 flex-1 appearance-none border-none bg-transparent px-0 py-2 text-palette-gray-800 outline-none placeholder:text-semantic-text-teritary"
                    placeholder="Enter your email"
                    aria-label="Enter your email"
                    autoCorrect="off"
                    autoCapitalize="off"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                  />
                  <button
                    type="submit"
                    disabled={!email.trim()}
                    className="typo-14-semibold h-8 shrink-0 cursor-pointer whitespace-nowrap rounded-[6px] border-none bg-semantic-fill-strong px-[10px] text-semantic-text-strong-inverse transition-opacity duration-200 hover:opacity-80 disabled:cursor-not-allowed disabled:opacity-40"
                  >
                    Subscribe
                  </button>
                </div>
              </form>
              <p className="typo-12-medium mx-0 mt-3 mb-0 text-palette-gray-550 lg:mt-[14px]">
                By subscribing, you agree to our Privacy Policy and Terms and Conditions. You may unsubscribe anytime.
              </p>
            </div>
            <div className="mt-2 text-[14px] leading-[1.6]">
              <a
                href={trustpilotHref}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-2 leading-none text-semantic-text-primary no-underline hover:opacity-75"
                aria-label="Trustpilot: Excellent 4.8 out of 5"
              >
                <strong className="text-[16px] font-bold lg:text-[14px]">Excellent</strong>
                <span className="text-[15px] font-medium lg:text-[13px]">4.8 out of 5</span>
                <svg className="ml-[2px] size-5 lg:size-[17px]" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
                  <polygon points="12,1.5 15.09,8.26 22.5,9.27 17.25,14.14 18.68,21.5 12,17.77 5.32,21.5 6.75,14.14 1.5,9.27 8.91,8.26" fill="#00B67A" />
                </svg>
                <span className="text-[16px] font-semibold tracking-[-0.01em] lg:text-[14px]">Trustpilot</span>
              </a>
            </div>
            <div className="h-0 min-[990px]:-mt-[6px]"></div>
          </div>
          <div className="flex flex-col lg:flex-none lg:flex-row lg:gap-3">
            <FooterMenu menu={policies} />
            <div className="lg:flex lg:flex-col lg:gap-[28px]">
              {rest.map((m) => (
                <FooterMenu key={m.group} menu={m} />
              ))}
            </div>
            <div className={`flex h-[67px] items-center justify-between py-4 lg:w-[160px] lg:min-w-[160px] lg:flex-col lg:items-start lg:justify-start lg:py-0 ${pinkTop}`}>
              <p className={`mx-0 mt-0 text-[rgba(0,0,0,0.81)] ${colTitle}`}>Stay Connected</p>
              <div className="flex flex-row items-center gap-6 pr-1 lg:flex-col lg:items-start lg:gap-0">
                <a href={social.instagram} className="lg:typo-12-medium flex h-[33px] items-center gap-2 text-[rgba(0,0,0,0.81)] no-underline hover:opacity-75 lg:min-h-[30px]" aria-label="Instagram" target="_blank" rel="noopener noreferrer">
                  <svg className="size-8 shrink-0 lg:size-3" width="12" height="12" viewBox="0 0 12 12" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
                      <path
                        fillRule="evenodd"
                        clipRule="evenodd"
                        d="M5.98901 0.000755339C7.61833-0.00236356 7.8228 0.00344576 8.46264 0.0320053C9.10122 0.0596179 9.53785 0.160661 9.91967 0.308373C10.3144 0.46059 10.6494 0.665484 10.9831 0.997826C11.3171 1.33077 11.5233 1.665 11.6775 2.05935C11.8265 2.44068 11.9284 2.87673 11.9587 3.5154C11.9891 4.15527 11.9966 4.35973 11.9998 5.98904C12.0029 7.61776 11.9965 7.82255 11.9685 8.46267C11.9408 9.10098 11.8399 9.53808 11.6921 9.9197C11.5395 10.3145 11.3351 10.6494 11.0027 10.9832C10.67 11.3172 10.3356 11.5232 9.94116 11.6775C9.55965 11.8264 9.12354 11.9283 8.4851 11.9588C7.84539 11.9891 7.64081 11.9967 6.01147 11.9998C4.38249 12.0029 4.17783 11.9967 3.53784 11.9685C2.89945 11.9406 2.46329 11.8397 2.08178 11.6922C1.68679 11.5394 1.35125 11.3354 1.01733 11.0027C0.68323 10.6699 0.476961 10.3356 0.322992 9.94118C0.173734 9.56001 0.0722473 9.1242 0.0417423 8.48611C0.0112605 7.84588 0.00384682 7.64069 0.000726638 6.0115C-0.00239209 4.38237 0.00389683 4.17793 0.0319766 3.53786C0.0600761 2.89924 0.160638 2.46275 0.308344 2.08083C0.460935 1.68627 0.665041 1.35138 0.997797 1.01736C1.33041 0.683427 1.66492 0.476741 2.05932 0.323021C2.44034 0.173735 2.87694 0.0718922 3.51538 0.041771C4.1552 0.0110586 4.35998 0.00387511 5.98901 0.000755339ZM6.07495 3.09939C4.3736 3.10275 2.99639 4.48499 2.99975 6.1863C3.00307 7.88789 4.3854 9.26384 6.08666 9.26052C7.78802 9.25716 9.16494 7.87612 9.16186 6.17458C9.1585 4.47354 7.7766 3.0962 6.07495 3.09939ZM6.0769 4.18044C7.18132 4.17828 8.07864 5.07189 8.0808 6.17654C8.08291 7.28109 7.18928 8.17821 6.08471 8.18044C4.98052 8.1826 4.08303 7.28884 4.0808 6.18435C4.07888 5.07998 4.97277 4.18243 6.0769 4.18044ZM9.7185 1.49978C9.32102 1.50062 8.99903 1.82419 8.99975 2.22146C9.00049 2.61876 9.32412 2.9409 9.72143 2.94021C10.119 2.93949 10.4408 2.61599 10.4402 2.21853C10.4393 1.82125 10.116 1.49906 9.7185 1.49978Z"
                        fill="currentColor"
                      />
                  </svg>
                  <span className="typo-12-medium hidden text-semantic-text-primary lg:inline">Instagram</span>
                </a>
                <a href={social.tiktok} className="lg:typo-12-medium flex h-[33px] items-center gap-2 text-[rgba(0,0,0,0.81)] no-underline hover:opacity-75 lg:min-h-[30px]" aria-label="TikTok" target="_blank" rel="noopener noreferrer">
                  <svg className="size-8 shrink-0 lg:size-3" width="32" height="32" viewBox="0 0 32 32" fill="none" xmlns="http://www.w3.org/2000/svg">
                      <rect width="32" height="32" rx="10" fill="#121212" />
                      <path
                        d="M20.3251 14.1894C21.48 15.0179 22.8948 15.5053 24.4229 15.5053V12.5544C24.1337 12.5545 23.8452 12.5242 23.5623 12.4641V14.7868C22.0344 14.7868 20.6198 14.2994 19.4646 13.4709V19.4929C19.4646 22.5054 17.0312 24.9473 14.0296 24.9473C12.9096 24.9473 11.8686 24.6075 11.0039 24.0247C11.9909 25.0375 13.3672 25.6657 14.8899 25.6657C17.8917 25.6657 20.3253 23.2238 20.3253 20.2112V14.1894H20.3251ZM21.3867 11.2123C20.7965 10.5651 20.409 9.72888 20.3251 8.80435V8.4248H19.5096C19.7149 9.59988 20.4151 10.6038 21.3867 11.2123ZM12.9024 21.713C12.5727 21.2791 12.3945 20.7483 12.3953 20.2025C12.3953 18.8248 13.5083 17.7076 14.8815 17.7076C15.1374 17.7076 15.3918 17.7469 15.6356 17.8245V14.8077C15.3506 14.7685 15.063 14.7518 14.7755 14.7579V17.1061C14.5314 17.0285 14.2769 16.989 14.0209 16.9893C12.6477 16.9893 11.5348 18.1063 11.5348 19.4843C11.5348 20.4586 12.0911 21.3021 12.9024 21.713Z"
                        fill="#FF004F"
                      />
                      <path
                        d="M19.4667 13.4709C20.6219 14.2993 22.0366 14.7868 23.5645 14.7868V12.464C22.7116 12.2817 21.9566 11.8344 21.3889 11.2123C20.4172 10.6037 19.7171 9.59982 19.5118 8.4248H17.3697V20.2111C17.3649 21.5851 16.2537 22.6977 14.8835 22.6977C14.0761 22.6977 13.3587 22.3114 12.9044 21.713C12.0931 21.3021 11.5368 20.4585 11.5368 19.4843C11.5368 18.1065 12.6498 16.9893 14.023 16.9893C14.2861 16.9893 14.5396 17.0304 14.7775 17.1062V14.758C11.8286 14.8191 9.45703 17.2372 9.45703 20.2111C9.45703 21.6957 10.0476 23.0415 11.0061 24.0248C11.8709 24.6075 12.9118 24.9473 14.0318 24.9473C17.0335 24.9473 19.4668 22.5053 19.4668 19.4929V13.4709H19.4667Z"
                        fill="white"
                      />
                      <path
                        d="M23.5617 12.4636V11.8355C22.7926 11.8367 22.0386 11.6206 21.3861 11.2118C21.9637 11.8465 22.7243 12.2841 23.5617 12.4636ZM19.509 8.42441C19.4894 8.31211 19.4744 8.19907 19.464 8.0856V7.70605H16.5063V19.4924C16.5016 20.8663 15.3905 21.9788 14.0202 21.9788C13.6179 21.9788 13.238 21.883 12.9016 21.7127C13.3559 22.311 14.0733 22.6972 14.8807 22.6972C16.2508 22.6972 17.3621 21.5848 17.3669 20.2107V8.42441H19.509ZM14.7748 14.7576V14.089C14.5277 14.0551 14.2785 14.0381 14.0291 14.0382C11.0272 14.0381 8.59375 16.4802 8.59375 19.4924C8.59375 21.3809 9.55013 23.0453 11.0034 24.0243C10.0449 23.041 9.4543 21.6951 9.4543 20.2107C9.4543 17.2368 11.8258 14.8188 14.7748 14.7576Z"
                        fill="#00F2EA"
                      />
                  </svg>
                  <span className="typo-14-medium hidden text-semantic-text-primary lg:inline">TikTok</span>
                </a>
              </div>
            </div>
          </div>
        </div>
      </section>

      <section className="bg-[#FAFAFA]">
        <div className="mx-auto flex max-w-[1024px] flex-col p-4 min-[1048px]:px-0 min-[1048px]:pt-3 min-[1048px]:pb-6">
          <button
            className="group typo-16-semibold flex h-[55px] w-full items-center justify-between pr-1 text-left text-palette-gray-800 md:h-[50px] min-[990px]:hidden"
            aria-expanded={contactOpen}
            type="button"
            onClick={() => setContactOpen(!contactOpen)}
          >
            <span>Contact</span>
            <svg className="shrink-0 transition-transform duration-200 ease-linear group-aria-expanded:rotate-180" width="20" height="20" viewBox="0 0 24 24" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
              <path d="M6 9L12 15L18 9" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
            </svg>
          </button>
          <h2 className="typo-24-bold mx-0 mt-0 mb-5 hidden text-[rgba(0,0,0,0.81)] min-[990px]:block">Contact</h2>
          <div
            className={`overflow-hidden transition-[max-height,margin-top] duration-300 ease-[ease] min-[990px]:mt-0 min-[990px]:overflow-visible ${contactOpen ? 'max-h-[800px]' : 'max-h-0 min-[990px]:max-h-none'}`}
            aria-hidden={!contactOpen}
          >
            <div className="mb-4">
              <div className="flex h-[21px] items-center"></div>
              <img width="86" height="18" src={contact.logo} alt="Company logo" className="mb-2 h-[18px] w-auto object-contain" />
              <p className="typo-12-medium m-0 text-palette-gray-550">{contact.company}</p>
            </div>
            <div className="mb-4">
              <p className="typo-14-medium min-[990px]:typo-12-semibold mt-0 mb-1 text-palette-gray-800">{contact.hostingLabel}</p>
              <p className="typo-12-medium m-0 text-palette-gray-550">{contact.hosting}</p>
            </div>
            <div className="mb-0">
              <p className="typo-12-medium m-0 text-palette-gray-550">{contact.law}</p>
              <div className="h-4 min-[990px]:h-6"></div>
            </div>
          </div>
          <div className="h-px bg-semantic-border-secondary"></div>
        </div>
        <div className="mx-auto flex max-w-[1024px] flex-col gap-[10px] px-4 pb-40 min-[990px]:flex-row min-[990px]:items-center min-[990px]:px-0">
          <p className="typo-12-medium m-0 text-semantic-text-primary min-[990px]:ml-auto min-[990px]:text-right">{contact.copyright}</p>
        </div>
      </section>
    </>
  )
}
